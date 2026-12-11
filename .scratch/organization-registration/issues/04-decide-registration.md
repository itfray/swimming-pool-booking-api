# 04: Approve or reject registrations

**What to build:** An administrator can make exactly one terminal decision on a pending application; approval creates the organization and owner membership, while rejection records a required reason.

**Blocked by:** 01 - Submit organization registration; 03 - List and view registration applications

**Status:** ready-for-agent

- [ ] Decision operations require an administrator and deny unauthenticated or non-administrator callers.
- [ ] Rejection requires a non-blank reason and changes the application to rejected without creating an organization.
- [ ] Approval creates exactly one organization and links the applicant as its owner.
- [ ] Approval and rejection persist atomically as terminal decisions.
- [ ] A second decision on an approved or rejected application returns 409 Conflict and makes no changes.
