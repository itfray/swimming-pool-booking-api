# 05: Verify the complete registration workflow

**What to build:** The real API workflow is verified with authentication and persistence, covering submission, queue privacy, pending limits, approval, rejection, and terminal decision behavior.

**Blocked by:** 02 - Enforce pending application limit; 03 - List and view registration applications; 04 - Approve or reject registrations

**Status:** ready-for-agent

- [ ] E2E tests cover validation, missing local users, status filtering, pagination, and applicant UID inclusion.
- [ ] Applicant list/detail privacy and administrator cross-applicant access are verified.
- [ ] Unauthenticated operations and non-administrator decisions are denied.
- [ ] Approval persistence assertions confirm exactly one organization and one owner membership.
- [ ] Rejection persistence assertions confirm the reason and no organization creation.
- [ ] Repeat decisions are verified as conflicts and test cleanup leaves no residual data.
- [ ] E2E tests verify ascending and descending submission-date sorting for applicant and administrator views.
- [ ] E2E tests verify profile-field filters, including combinations with status filters, for applicant and administrator views.
