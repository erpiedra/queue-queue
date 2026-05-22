#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
API_TOKEN="${API_TOKEN:-dev-token}"
REQUESTS="${REQUESTS:-12}"

WAITLIST_NAME="Rate Limit Smoke $(date +%s)"

echo "Creating waitlist on ${BASE_URL}"
create_response="$(
	curl -sS -X POST "${BASE_URL}/api/waitlists" \
		-H "Authorization: Bearer ${API_TOKEN}" \
		-H "Content-Type: application/json" \
		-d "{\"name\":\"${WAITLIST_NAME}\"}"
)"

public_id="$(printf '%s' "${create_response}" | sed -n 's/.*"id":"\([^"]*\)".*/\1/p')"

if [[ -z "${public_id}" ]]; then
	echo "Could not read waitlist id from response:"
	echo "${create_response}"
	exit 1
fi

echo "Posting ${REQUESTS} signups to /api/waitlists/${public_id}/signups"
for request_number in $(seq 1 "${REQUESTS}"); do
	status="$(
		curl -sS -o /tmp/queue-rate-limit-response.json -w "%{http_code}" \
			-X POST "${BASE_URL}/api/waitlists/${public_id}/signups" \
			-H "Content-Type: application/json" \
			-d "{\"email\":\"rate-limit-${request_number}@example.com\"}"
	)"

	printf "%02d -> %s" "${request_number}" "${status}"
	if [[ "${status}" == "429" ]]; then
		printf " "
		cat /tmp/queue-rate-limit-response.json
	else
		printf "\n"
	fi
done
