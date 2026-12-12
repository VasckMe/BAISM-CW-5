from fastapi import FastAPI
from pydantic import BaseModel
import time

app = FastAPI()

state = {"public_key": None}

class KeyIn(BaseModel):
    public_key: str

@app.post("/register-key")
def register_key(body: KeyIn):
    state["public_key"] = body.public_key
    return {"status": "ok"}

@app.get("/get-secret")
def get_secret():
    return {"encrypted_secret": "TODO"}

@app.get("/get-message")
def get_message():
    return {"ciphertext": f"Pozdrowienia z serwera, czas: {int(time.time())}"}