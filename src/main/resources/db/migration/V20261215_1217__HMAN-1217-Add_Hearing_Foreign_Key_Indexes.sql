CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_hearing_attendee_details_hearing_day_id
    ON public.hearing_attendee_details (hearing_day_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_hearing_day_details_hearing_response_id
    ON public.hearing_day_details (hearing_response_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_hearing_day_panel_hearing_day_id
    ON public.hearing_day_panel (hearing_day_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_hearing_channels_case_hearing_id
    ON public.hearing_channels (case_hearing_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_change_reasons_case_hearing_id
    ON public.change_reasons (case_hearing_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_hearing_party_case_hearing_id
    ON public.hearing_party (case_hearing_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_individual_detail_tech_party_id
    ON public.individual_detail (tech_party_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_organisation_detail_tech_party_id
    ON public.organisation_detail (tech_party_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_case_categories_case_hearing_id
    ON public.case_categories (case_hearing_id);
