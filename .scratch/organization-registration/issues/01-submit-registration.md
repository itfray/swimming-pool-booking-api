# 01: Submit organization registration

**What to build:** An authenticated applicant can submit a complete organization profile, receive a 201 response with a pending application, and have the application linked to their existing local account.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] A submitted application is persisted with the pending status and the applicant's local UID.
- [ ] Every organization profile field is required and the contact email is format-validated.
- [ ] Submission is rejected when the authenticated user has no local user record.
- [ ] The response includes the application ID, applicant UID, submitted profile, and pending status.
- [ ] Contact emails are not unique across applications or organizations.
- [ ] The application record includes a submission timestamp used by date sorting.
