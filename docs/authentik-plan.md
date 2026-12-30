# Plan: sign-in with Authentik in Statistics-UI

Status: built, not released. Depends on StatisticsService `docs/authentik-plan.md`, which holds the decisions, groups
and API. Standard: `general/04-backend` (Identity and roles), `kotlin/06-compose-multiplatform`.

## Where we are

`auth/ProviderSignIn` (web redirect, desktop loopback with the system browser) signs in through the backend, which
returns an opaque session token. There is a password form, a users screen with role editing, and dashboards are shared
with people picked from the user list.

## Target

Authorization Code with PKCE as a public client, straight against Authentik. The access token goes out as
`Authorization: Bearer`. The backend keeps no users, so the app has no password form and no user management, and
dashboards are shared with Authentik groups.

## Steps

1. PKCE in `commonMain`: verifier from secure random bytes, SHA-256 challenge, both from `ktor-utils`, so
   no crypto library is needed.
2. `ProviderSignIn`: build the authorize URL from `GET /auth/config`, check `state`, exchange the code at the token
   endpoint with the Ktor client. On the web the verifier and `state` must survive the redirect, so they go to
   `sessionStorage` and are deleted after the exchange.
3. `Session` keeps the access token and its expiry in memory only, on every target. No refresh token: on expiry or 401
   the app shows the sign-in button, and the Authentik session usually makes the redirect silent.
4. `PlatformApi`: bearer token, 401 means sign in again, 403 without a role means a "No access, ask an admin" screen.
5. `LoginScreen`: one "Sign in with Authentik" button. Remove the password form and the password change.
6. Remove the users screen. Account shows name, e-mail, role and teams from `GET /me`; admins get a link to Authentik.
7. Sharing: `Shares` holds group names. The editor shows the caller's teams plus the groups already on the dashboard,
   without the `statistics-team-` prefix. Visibility `users` becomes `groups`. No teams: say that an admin adds them
   in Authentik.
8. The Edit button follows `canEdit` of the dashboard instead of the role alone.
9. Sign out: open Authentik's `end_session_endpoint` with `id_token_hint` and clear the session. Authentik returns to
   the app only with that hint, so `Session` keeps the ID token next to the access token.

## Tests

- Unit: PKCE vector from RFC 7636, authorize URL, callback parser (exists), token response.
- State: signed out, signed in, expired, no role, sharing with and without teams, `canEdit` false.
- Manual: web and desktop against the live Authentik.

## Risks

- The web app works only at `https://statistics.<domain>/`. Authentik knows no other web address, so sign-in cannot
  work at `http://statistics.home.arpa/`. That host stays for device ingestion.
- Release together with the backend: there is no transition mode.
- A page reload loses the token and goes through the redirect again.
- The desktop loopback port is random and must match the redirect regex in Authentik.
