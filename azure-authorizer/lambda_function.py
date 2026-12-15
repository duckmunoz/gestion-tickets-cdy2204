import jwt

ISSUER = "https://gestionticketspm2026.b2clogin.com/f09ae7a2-eac5-4cf9-97aa-cea904505bbf/v2.0/"
AUDIENCE = "63422790-57c0-4fb9-8523-97b6c51c3e62"
JWKS = "https://gestionticketspm2026.b2clogin.com/f09ae7a2-eac5-4cf9-97aa-cea904505bbf/b2c_1_signin_signup/discovery/v2.0/keys"
POLICY = "b2c_1_signin_signup"

jwks_client = jwt.PyJWKClient(JWKS, timeout=5)

def lambda_handler(event, context):
    try:
        headers = event.get("headers") or {}
        headers = {k.lower(): v for k, v in headers.items()}
        auth = headers.get("authorization", "")

        if not auth.lower().startswith("bearer "):
            return {"isAuthorized": False}

        token = auth.split(" ", 1)[1].strip()
        key = jwks_client.get_signing_key_from_jwt(token)

        claims = jwt.decode(
            token,
            key.key,
            algorithms=["RS256"],
            audience=AUDIENCE,
            issuer=ISSUER,
            options={"require": ["exp", "iss", "aud"]}
        )

        policy = claims.get("tfp") or claims.get("acr") or ""
        scopes = claims.get("scp", "").split()

        if policy.lower() != POLICY:
            return {"isAuthorized": False}

        if "access_as_user" not in scopes:
            return {"isAuthorized": False}

        return {"isAuthorized": True}

    except Exception as exc:
        print("JWT rechazado:", type(exc).__name__)
        return {"isAuthorized": False}