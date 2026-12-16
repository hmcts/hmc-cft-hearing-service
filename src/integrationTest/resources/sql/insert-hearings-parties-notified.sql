-- Hearing with no hearing responses
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000001, 'LISTED', '2026-08-01 09:00:00', '2026-08-01 09:05:00');

-- Hearing with two different hearing responses, all unnotified
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000002, 'LISTED', '2026-08-01 10:00:00', '2026-08-01 10:05:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(221, 2000000002, '2026-08-01 10:30:00', 'listing case status', 1,
 null, '{"serviceData": "service data"}', '2026-08-01 10:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(222, 2000000002, '2026-08-01 10:40:00', 'listing case status', 2,
 null, '{"serviceData": "service data"}', '2026-08-01 10:40:00');

-- Hearing with three hearing responses, second and third with the same details, first and third already notified
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000003, 'LISTED', '2026-08-01 11:00:00', '2026-08-01 11:05:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(231, 2000000003, '2026-08-01 11:30:00', 'listing case status', 1,
 '2026-08-01 11:35:00', '{"serviceData": "service data"}', '2026-08-01 11:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(232, 2000000003, '2026-08-01 11:40:00', 'listing case status', 2,
 null, '{"serviceData": "service data"}', '2026-08-01 11:40:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(233, 2000000003, '2026-08-01 11:40:00', 'listing case status', 2,
 '2026-08-01 11:45:00', '{"serviceData": "service data"}', '2026-08-01 11:40:00');

-- Hearing with three hearing responses, first and second with the same details, all unnotified
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000004, 'LISTED', '2026-08-01 12:00:00', '2026-08-01 12:05:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(241, 2000000004, '2026-08-01 12:30:00', 'listing case status', 1,
 null, '{"serviceData": "service data"}', '2026-08-01 12:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(242, 2000000004, '2026-08-01 12:30:00', 'listing case status', 1,
 null, '{"serviceData": "service data"}', '2026-08-01 12:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(243, 2000000004, '2026-08-01 12:40:00', 'listing case status', 2,
 null, '{"serviceData": "service data"}', '2026-08-01 12:40:00');

INSERT INTO case_hearing_request
(case_hearing_id, hmcts_service_code, hearing_request_received_date_time, hearing_request_version, hearing_id)
VALUES
(341, 'TEST', '2026-08-01 12:00:00', 1, 2000000004);

INSERT INTO case_hearing_request
(case_hearing_id, hmcts_service_code, hearing_request_received_date_time, hearing_request_version, hearing_id)
VALUES
(342, 'TEST', '2026-08-01 12:35:00', 2, 2000000004);

-- Hearing with three hearing responses, second and third with the same details, all unnotified
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000005, 'LISTED', '2026-08-01 13:00:00', '2026-08-01 13:05:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(251, 2000000005, '2026-08-01 13:30:00', 'listing case status', 1,
 null, '{"serviceData": "service data"}', '2026-08-01 13:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(252, 2000000005, '2026-08-01 13:40:00', 'listing case status', 2,
 null, '{"serviceData": "service data"}', '2026-08-01 13:40:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(253, 2000000005, '2026-08-01 13:40:00', 'listing case status', 2,
 null, '{"serviceData": "service data"}', '2026-08-01 13:40:00');

INSERT INTO case_hearing_request
(case_hearing_id, hmcts_service_code, hearing_request_received_date_time, hearing_request_version, hearing_id)
VALUES
(351, 'TEST', '2026-08-01 13:00:00', 1, 2000000005);

INSERT INTO case_hearing_request
(case_hearing_id, hmcts_service_code, hearing_request_received_date_time, hearing_request_version, hearing_id)
VALUES
(352, 'TEST', '2026-08-01 13:35:00', 2, 2000000005);

-- Hearing with two hearing responses, one notified and one not notified
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000006, 'LISTED', '2026-08-01 14:00:00', '2026-08-01 14:05:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(261, 2000000006, '2026-08-01 14:30:00', 'listing case status', 1,
 '2026-08-01 14:35:00', '{"serviceData": "service data"}', '2026-08-01 14:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(262, 2000000006, '2026-08-01 14:40:00', 'listing case status', 2,
 null, '{"serviceData": "service data"}', '2026-08-01 14:40:00');

-- Hearing with two hearing responses, both notified
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000007, 'LISTED', '2026-08-01 15:00:00', '2026-08-01 15:05:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(271, 2000000007, '2026-08-01 15:30:00', 'listing case status', 1,
 '2026-08-01 15:35:00', '{"serviceData": "service data"}', '2026-08-01 15:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(272, 2000000007, '2026-08-01 15:40:00', 'listing case status', 2,
 '2026-08-01 15:45:00', '{"serviceData": "service data"}', '2026-08-01 15:40:00');

-- Hearing with three hearing responses, two with the same details, all notified
INSERT INTO hearing
(hearing_id, status, created_date_time, updated_date_time)
VALUES
(2000000008, 'LISTED', '2026-08-01 16:00:00', '2026-08-01 16:05:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(281, 2000000008, '2026-08-01 16:30:00', 'listing case status', 1,
 '2026-08-01 16:35:00', '{"serviceData": "service data"}', '2026-08-01 16:30:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(282, 2000000008, '2026-08-01 16:40:00', 'listing case status', 2,
 '2026-08-01 16:45:00', '{"serviceData": "service data"}', '2026-08-01 16:40:00');

INSERT INTO hearing_response
(hearing_response_id, hearing_id, received_date_time, listing_case_status, request_version,
 parties_notified_datetime, service_data, created_date_time)
VALUES
(283, 2000000008, '2026-08-01 16:40:00', 'listing case status', 2,
 '2026-08-01 16:45:00', '{"serviceData": "service data"}', '2026-08-01 16:40:00');
