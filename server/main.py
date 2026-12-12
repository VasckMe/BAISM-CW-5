import base64, os, time
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from cryptography.hazmat.primitives import serialization, hashes
from cryptography.hazmat.primitives.asymmetric import padding
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

app = FastAPI()
state = {"public_key": None, "aes_key": None}

class KeyIn(BaseModel):
    public_key: str

@app.post("/register-key")
def register_key(body: KeyIn):
    der = base64.b64decode(body.public_key)
    state["public_key"] = serialization.load_der_public_key(der)
    state["aes_key"] = None
    return {"status": "ok"}

@app.get("/get-secret")
def get_secret():
    if state["public_key"] is None:
        raise HTTPException(400, "First send my a public key")
    if state["aes_key"] is None:
        state["aes_key"] = AESGCM.generate_key(bit_length=256)
    encrypted = state["public_key"].encrypt(
        state["aes_key"],
        padding.OAEP(
            mgf=padding.MGF1(algorithm=hashes.SHA1()),
            algorithm=hashes.SHA256(),
            label=None,
        ),
    )
    return {"encrypted_secret": base64.b64encode(encrypted).decode()}

@app.get("/get-message")
def get_message():
    if state["aes_key"] is None:
        raise HTTPException(400, "First create AES key")
    iv = os.urandom(12)
    text = f"Hello from server, time: {int(time.time())}".encode()
    ct_and_tag = AESGCM(state["aes_key"]).encrypt(iv, text, None)
    return {"ciphertext": base64.b64encode(iv + ct_and_tag).decode()}