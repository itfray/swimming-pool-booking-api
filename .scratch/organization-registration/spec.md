Status: ready-for-agent

# Organization Registration Applications

## Problem Statement

Organizations cannot currently apply for registration through the API. Administrators have no API workflow for reviewing applications, deciding whether to approve or reject them, or connecting an approved organization to the user who applied.

## Solution

Provide an authenticated organization-registration workflow. A user submits an application containing the organization profile details and can review their own applications and application details. Administrators can review all applications in a paginated queue, filtered by status or organization profile fields and sorted by submission date, and make one terminal decision per application. Applicants have the same sorting and profile-field filtering options for their own applications. Approval creates the organization and makes the applicant its owner; rejection records an administrator-provided reason.

## User Stories

1. As an authenticated user with a local account, I want to submit an organization registration application, so that an administrator can review my organization.
2. As an applicant, I want to provide the organization name, contact email, phone number, service street address, service city, service postal code, and service country, so that the application contains the information needed to create an organization.
3. As an applicant, I want all organization details required and my contact email validated, so that incomplete or malformed applications are not accepted.
4. As an applicant, I want a successful submission to return `201 Created` with the new application, so that I can identify the application and see that it is pending review.
5. As an applicant, I want my application associated with my authenticated local user account, so that an approved organization can be assigned to me.
6. As an applicant, I want the API to reject submission if I do not have a local user record, so that applications cannot be detached from a valid organization owner.
7. As an applicant, I want to submit up to five pending applications by default, so that I can apply for multiple organizations without creating an unbounded review queue.
8. As an operator, I want the pending-application limit configurable through a Spring application property, so that deployments can adjust the limit without code changes.
9. As an applicant, I want a submission beyond my configured pending limit rejected, so that the limit is consistently enforced.
10. As an administrator, I want to list applications in pages, so that I can review a large queue efficiently.
11. As an administrator, I want to filter the application list by status, so that I can focus on pending, approved, or rejected applications.
12. As an administrator, I want each application record to include its applicant's  user UID, so that I can distinguish the applicant from the organization's contact email.
13. As an administrator, I want each application record to show its submitted organization details and current status, so that I can make an informed decision.
14. As an administrator, I want to approve a pending application, so that the organization is created and the applicant becomes its owner.
15. As an administrator, I want to reject a pending application with a required reason, so that the applicant's organization is not created and the decision is recorded.
16. As an administrator, I want an approved or rejected application to be terminal, so that a decision cannot accidentally be changed by a later request.
17. As an unauthenticated caller, I want registration operations to require authentication, so that only authenticated users can submit applications or review application records.
18. As a non-administrator, I want decision operations denied, so that only administrators can approve or reject applications.
19. As an administrator, I want contact emails to be reusable across applications and organizations, so that duplicate contact addresses are not rejected without a business rule requiring uniqueness.
20. As an authenticated applicant, I want to list my own applications, so that I can track their review status.
21. As an authenticated applicant, I want to retrieve the full details and status of one of my applications, so that I can see exactly what I submitted and the decision made.
22. As an applicant, I want to be denied access to another applicant's application details, so that other users' submissions remain private.
23. As an administrator, I want to list and retrieve applications from any applicant, so that I can review and manage the registration queue.
24. As an applicant or administrator, I want to sort the application list by submission date, so that I can review applications chronologically.
25. As an applicant or administrator, I want to filter applications by organization name, contact email, phone number, service address, city, postal code, or country, so that I can narrow the application queue.

## Implementation Decisions

- Add the versioned API routes:
  - `POST /v1/organizations/registrations` for authenticated user submissions.
  - `GET /v1/organizations/registrations` for paginated application listing. Authenticated applicants see only their own applications; administrators see all applications.
  - `GET /v1/organizations/registrations/{id}` for retrieving the full application details, including status. Only the applicant who owns the application or an administrator can access it.
  - `PUT /v1/organizations/registrations/{id}` for administrator decisions.
- Require every organization profile field: `name`, `contactEmail`, `phoneNumber`, `serviceStreetAddress`, `serviceCity`, `servicePostalCode`, and `serviceCountry`. Follow the existing API's camelCase JSON naming convention and validate `contactEmail` as an email address.
- A new application starts with status `PENDING`. The supported terminal statuses are `APPROVED` and `REJECTED`.
- Associate an application with the already-existing local `User` identified by the authenticated UUID. Do not create a local User as a side effect of submission. Include the applicant's  user UID in application responses.
- Limit each applicant to five pending applications by default. Make the limit configurable with a Spring application property. Enforce the limit safely when concurrent submissions occur.
- Return `201 Created` and the created application from a successful submission. Reject requests over the pending limit with a conflict response.
- Require authentication for all registration operations. Applicants may list only their own applications and retrieve details only for applications they own. Administrators may list and retrieve any application and are the only users allowed to decide applications. The list returns all statuses unless a status filter is supplied and uses the existing zero-based `page`, `size`, and `sort` pagination conventions (default page 0 and size 20).
- Application list filtering is available for `name`, `contactEmail`, `phoneNumber`, `serviceStreetAddress`, `serviceCity`, `servicePostalCode`, and `serviceCountry`. Text filters use case-insensitive substring matching. Filters may be combined with the status filter.
- Application records include a submission timestamp. The list uses the existing `sort` convention, with `submittedAt` as the date-sort field, for example `sort=submittedAt,desc`.
- The default application sort is submission time descending, so the newest application appears first unless `sort` is supplied.
- The decision request selects `APPROVED` or `REJECTED`. A rejection requires a non-blank reason, which is stored on the application; approval has no rejection reason.
- Permit only a single transition from `PENDING` to either terminal status. Reject attempts to decide an already-decided application with a conflict response.
- Approval creates the Organization from the submitted profile fields and creates an owner membership linking it to the applicant. Persist the organization, membership, and decision atomically; a failed approval must not leave a partially created organization or a successful-looking decision.
- Contact email is not unique across applications or organizations.
- Use the existing OpenAPI-generated API/controller pattern, service and repository layers, DTO mappers, Liquibase migration, and authorization conventions.

## Testing Decisions

- Test observable HTTP behavior at the existing Rest Assured E2E seam with real authentication and persistence, covering the registration endpoints as a complete workflow.
- Cover successful submission and response fields; required-field and email validation; missing local user; the configured per-user pending limit; and independent counts for different users.
- Cover applicant list scoping, detail retrieval by the owning applicant, denial when an applicant requests another user's details, administrator listing and detail access across applicants, non-administrator denial of decision operations, unauthenticated access, pagination, status filtering, and inclusion of the applicant's UID.
- Cover sorting by submission date and combined filters for all organization profile fields in both applicant and administrator list views.
- Cover approval creating exactly one organization and owner membership, rejection storing a required reason without creating an organization, and prevention of repeat decisions.
- Follow the existing organization controller E2E tests for authentication setup, persistence assertions, and cleanup. Add focused controller-level tests only where request-validation behavior cannot be adequately expressed at the E2E seam.

## Out of Scope

- Applicants editing or withdrawing their applications.
- Administrator reassignment of an application to a different owner.
- Notifications to applicants about application decisions.
- Uniqueness enforcement for organization contact emails.
- Editing an organization profile after approval.
- Bulk application decisions or reopening a terminal application.

## Further Notes

- Successful approval must create both the Organization and its applicant-owner membership; approval is not merely a status update.
- Existing organization list endpoints use zero-based `page` and `size` pagination with a default size of 20. Use that convention for the application queue.
- Application list results are scoped by the caller's role: an applicant sees their own records, while an administrator sees all records. The detail endpoint returns the full record, including status, only to the owning applicant or an administrator.
- The applicant and administrator list views support the same submission-date sorting and organization profile-field filtering.
