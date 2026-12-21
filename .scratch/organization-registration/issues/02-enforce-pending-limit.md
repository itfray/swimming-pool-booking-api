# 02: Enforce pending application limit

**What to build:** Applicants cannot create more than a deployment-configured number of pending applications, while simultaneous submissions and separate applicants are handled correctly.

**Blocked by:** 01 - Submit organization registration

**Status:** done

- [x] The limit defaults to five pending applications per applicant.
- [x] A Spring application property configures the limit per deployment.
- [x] Submission beyond the limit returns 409 Conflict.
- [x] Concurrent submissions cannot bypass the limit. Returns 423 Locked for many concurrent applications in the same time
- [x] Pending counts are independent for different applicants.
