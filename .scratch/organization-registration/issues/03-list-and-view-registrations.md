# 03: List and view registration applications

**What to build:** Applicants can track their own registration queue and full application details, while administrators can page through and inspect applications from every applicant.

**Blocked by:** 01 - Submit organization registration

**Status:** ready-for-agent

- [ ] The registration list uses zero-based page and size pagination, with a default size of 20.
- [ ] The list can be filtered by pending, approved, or rejected status.
- [ ] Applicants see only their own applications.
- [ ] Applicants cannot retrieve another applicant's application details.
- [ ] Administrators can list and retrieve applications for any applicant.
- [ ] List and detail responses include the applicant UID and complete submitted profile.
- [ ] The list can be sorted by submission date in ascending or descending order.
- [ ] The list can be filtered by name, contact email, phone number, service street address, city, postal code, and country using case-insensitive substring matching.
- [ ] Profile-field filters can be combined with the status filter.
- [ ] The newest application is listed first by default.
