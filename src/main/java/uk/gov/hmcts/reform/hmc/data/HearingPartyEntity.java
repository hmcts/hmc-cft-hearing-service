package uk.gov.hmcts.reform.hmc.data;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.SecondaryTable;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.reform.hmc.model.PartyType;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Table(name = "hearing_party")
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@NoArgsConstructor
@SecondaryTable(name = "CASE_HEARING_REQUEST",
    pkJoinColumns = {
        @PrimaryKeyJoinColumn(name = "CASE_HEARING_ID")})
public class HearingPartyEntity extends BaseEntity implements Serializable {

    private static final long serialVersionUID = -1378995263864233869L;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_hearing_id")
    private CaseHearingRequestEntity caseHearing;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE,
        generator = "tech_party_id_seq_generator")
    @SequenceGenerator(name = "tech_party_id_seq_generator",
        sequenceName = "tech_party_id_seq", allocationSize = 1)
    @Column(name = "tech_party_id", nullable = false)
    private Long techPartyId;

    @Column(name = "party_reference", nullable = false)
    private String partyReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "party_type", nullable = false)
    private PartyType partyType;

    @Column(name = "party_role_type")
    private String partyRoleType;

    @OneToOne(mappedBy = "hearingParty", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private IndividualDetailEntity individualDetailEntity;

    @OneToOne(mappedBy = "hearingParty", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private OrganisationDetailEntity organisationDetailEntity;

    @OneToMany(mappedBy = "hearingParty", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private List<UnavailabilityEntity> unavailabilityEntity;

    @OneToMany(mappedBy = "hearingParty", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private List<ContactDetailsEntity> contactDetailsEntity;

    @OneToMany(mappedBy = "hearingParty", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private List<ReasonableAdjustmentsEntity> reasonableAdjustmentsEntity;

    @OneToMany(mappedBy = "sourceTechParty", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private List<PartyRelationshipDetailsEntity> partyRelationshipDetailsEntity;

    public HearingPartyEntity(HearingPartyEntity original) {
        this.caseHearing = original.caseHearing;
        this.techPartyId = original.techPartyId;
        this.partyReference = original.partyReference;
        this.partyType = original.partyType;
        this.partyRoleType = original.partyRoleType;
        this.individualDetailEntity =  original.individualDetailEntity;
        this.organisationDetailEntity =  original.organisationDetailEntity;
        this.unavailabilityEntity =  original.unavailabilityEntity;
        this.contactDetailsEntity =  original.contactDetailsEntity;
        this.reasonableAdjustmentsEntity =  original.reasonableAdjustmentsEntity;
        this.partyRelationshipDetailsEntity =  original.partyRelationshipDetailsEntity;
    }

    public HearingPartyEntity copyForNewRequest() {
        HearingPartyEntity copy = new HearingPartyEntity(this);
        copyUnavailability(copy);
        copyContactDetails(copy);
        copyReasonableAdjustments(copy);
        copyIndividualDetails(copy);
        copyOrganisationDetails(copy);
        copyPartyRelationshipDetails(copy);
        copy.setTechPartyId(null);
        return copy;
    }

    private void copyIndividualDetails(HearingPartyEntity copy) {
        //IndividualDetailEntity
        if (null != copy.getIndividualDetailEntity()) {
            IndividualDetailEntity copySubValue = new IndividualDetailEntity(copy.getIndividualDetailEntity());
            copySubValue.setId(null);
            copySubValue.setHearingParty(copy);
            copy.setIndividualDetailEntity(copySubValue);
        }
    }

    private void copyOrganisationDetails(HearingPartyEntity copy) {
        //OrganisationDetailEntity
        if (null != copy.getOrganisationDetailEntity()) {
            OrganisationDetailEntity copySubValue =
                 new OrganisationDetailEntity(copy.getOrganisationDetailEntity());
            copySubValue.setId(null);
            copySubValue.setHearingParty(copy);
            copy.setOrganisationDetailEntity(copySubValue);
        }
    }

    private void copyUnavailability(HearingPartyEntity copy) {
        //UnavailabilityEntity
        List<UnavailabilityEntity> unavailabilityEntityList = new ArrayList<>();
        if (null != copy.getUnavailabilityEntity()) {
            for (UnavailabilityEntity ue : copy.getUnavailabilityEntity()) {
                UnavailabilityEntity copySubValue = new UnavailabilityEntity(ue);
                copySubValue.setId(null);
                copySubValue.setHearingParty(copy);
                unavailabilityEntityList.add(copySubValue);
            }
        }
        copy.setUnavailabilityEntity(unavailabilityEntityList);
    }

    private void copyContactDetails(HearingPartyEntity copy) {
        //ContactDetailsEntity
        List<ContactDetailsEntity> contactDetailsEntityList = new ArrayList<>();
        if (null != copy.getContactDetailsEntity()) {
            for (ContactDetailsEntity cde : copy.getContactDetailsEntity()) {
                ContactDetailsEntity copySubValue =  new ContactDetailsEntity(cde);
                copySubValue.setId(null);
                copySubValue.setHearingParty(copy);
                contactDetailsEntityList.add(copySubValue);
            }
        }
        copy.setContactDetailsEntity(contactDetailsEntityList);
    }

    private void copyReasonableAdjustments(HearingPartyEntity copy) {
        //ReasonableAdjustmentsEntity
        List<ReasonableAdjustmentsEntity> reasonableAdjustmentsEntityList = new ArrayList<>();
        if (null != copy.getReasonableAdjustmentsEntity()) {
            for (ReasonableAdjustmentsEntity rae : copy.getReasonableAdjustmentsEntity()) {
                ReasonableAdjustmentsEntity copySubValue = new ReasonableAdjustmentsEntity(rae);
                copySubValue.setId(null);
                copySubValue.setHearingParty(copy);
                reasonableAdjustmentsEntityList.add(copySubValue);
            }
        }
        copy.setReasonableAdjustmentsEntity(reasonableAdjustmentsEntityList);
    }

    private void copyPartyRelationshipDetails(HearingPartyEntity copy) {
        //PartyRelationshipDetailsEntity
        List<PartyRelationshipDetailsEntity> partyRelationshipDetailsEntityList = new ArrayList<>();
        if (null != copy.getPartyRelationshipDetailsEntity()) {
            for (PartyRelationshipDetailsEntity prde : copy.getPartyRelationshipDetailsEntity()) {
                PartyRelationshipDetailsEntity copySubValue = new PartyRelationshipDetailsEntity(prde);
                copySubValue.setPartyRelationshipDetailsId(null);
                copySubValue.setSourceTechParty(copy);
                partyRelationshipDetailsEntityList.add(copySubValue);
            }
        }
        copy.setPartyRelationshipDetailsEntity(partyRelationshipDetailsEntityList);
    }
}
