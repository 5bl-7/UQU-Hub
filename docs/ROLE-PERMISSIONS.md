# UQU-Hub role permissions

| Capability | Student | Mentor | Admin |
|---|---:|---:|---:|
| Browse and download approved resources | Yes | Yes | Yes |
| Upload academic resources | No | Yes | No |
| Accept a request with meeting details (place or Discord/Teams/Zoom link) and change them later | No | Yes (own bookings) | No |
| See the meeting place or join link of an accepted session | Yes (own bookings) | Yes (own bookings) | No |
| Rate a completed session (once) | Yes (own bookings) | No | No |
| Read a mentor's reviews (score and comment, without student names) | Yes | Yes | Yes |
| Open a pending resource to review it | No | No | Yes |
| Approve or remove pending resources (one at a time, or all at once with Approve all) | No | No | Yes |
| Remove an approved resource | No | No | Yes |
| Create Student/Mentor accounts | No | No | Yes |
| Suspend/reactivate non-admin accounts | No | No | Yes |
| Soft-delete non-admin accounts | No | No | Yes |
| Approve mentor accounts | No | No | Yes |
| See every booking between students and mentors (read only) | No | No | Yes |

Account deletion is implemented as a soft delete: the account is hidden from administration lists and blocked from future sign-in, while historical bookings and related records are retained. Admin accounts are protected from deletion through this endpoint. Mentor accounts created by an administrator start as `PENDING` and require approval.

The resource-upload restriction is enforced in the Spring Security backend (`hasRole('MENTOR')`), not only by hiding the upload form in the browser.
