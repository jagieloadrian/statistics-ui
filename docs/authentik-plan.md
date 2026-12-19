# Plan: sign-in with Authentik in Statistics-UI

Status: plan, nothing built. Depends on StatisticsService `docs/authentik-plan.md` (phases 0 and 1). Standard:
`general/04-backend` (Identity and roles), `kotlin/06-compose-multiplatform`.

## Where we are

`auth/ProviderSignIn` (web redirect, desktop loopback with the system browser) sends the user through the backend,
which redeems the code and returns an opaque session token. The backend makes the PKCE verifier because the shared
code has no crypto. The login screen has a password form beside the provider button. Roles are edited in the users
screen.

## Target

Authorization Code with PKCE as a public client, straight against Authentik. The UI holds the access token and sends
it as `Authorization: Bearer`. No client secret, no password form, no role editing.

## Steps

1. PKCE in `commonMain`: a code verifier from secure random bytes and a SHA-256 challenge. Use
   `cryptography-kotlin` (all targets) behind one small `Pkce` object. Test with the RFC 7636 vector.
2. `ProviderSignIn`: build the authorize URL from `GET /auth/config` (issuer, client ID, scopes), keep `state` and
   verifier in memory, exchange the code at the token endpoint with the Ktor client. Web redirect URI is the page
   origin, desktop keeps the loopback receiver and its tests.
3. `Session` stores the access token and its expiry in memory. Web does not persist it. Desktop may keep it in
   `LocalStore`. No refresh token: on 401 or expiry the app repeats the authorize redirect, and Authentik's SSO
   session makes that one click or none.
4. `PlatformApi` sends the bearer token and turns 401 into "sign in again", 403 into a "no access, ask an admin to add
   you to a statistics group" state. Both screens exist as states in `UserStatesTest`.
5. `LoginScreen`: one "Sign in with Authentik" button, the provider name from config. Remove the password form,
   password change on the Account screen and local-user creation.
6. Users screen: read-only list of roles from the token groups. Remove role editing and the user delete. Managing
   people is done in Authentik, say so on the screen with a link.
7. Sign out: clear the session and call Authentik's `end_session_endpoint` (web redirect, desktop opens the browser).
8. Roles in the UI come from the same groups mapping as the backend, shown but never trusted: the backend decides.

## Tests

- Unit: Pkce vector, authorize URL builder, callback parser (exists), token response parser.
- State tests: signed out, signed in, expired, no-group 403.
- Manual: quickstart on web and desktop against a live Authentik.

## Order and risks

- Ship the UI after the backend runs with `AUTH_MODE=both`, then switch the backend to `oidc`.
- Web token in memory means a reload signs in again silently through the redirect. Fine on a LAN.
- Desktop loopback port is random: it must match the redirect regex in Authentik.
