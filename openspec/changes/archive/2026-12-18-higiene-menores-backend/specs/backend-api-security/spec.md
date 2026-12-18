# Spec Delta

## MODIFIED Requirements

### Requirement: User session termination
The system SHALL terminate the authenticated user session on logout and coordinate
single sign-out with Keycloak. The logout endpoint SHALL accept POST requests only;
GET requests to the logout endpoint SHALL NOT be processed as a logout and SHALL NOT
invalidate the session, so that a session cannot be terminated by a passive or
accidental GET navigation (for example an embedded resource or a crafted link).

#### Scenario: Logout
- **WHEN** an authenticated user sends a POST request to the logout endpoint
- **THEN** the system SHALL invalidate the session and redirect the user-agent to the
  Keycloak logout endpoint, coordinating single sign-out

#### Scenario: GET request does not terminate the session
- **WHEN** a GET request is made to the logout endpoint
- **THEN** the system SHALL NOT process it as a logout and the user session SHALL
  remain valid