import random
import secrets

from flask import Flask, abort, g, jsonify, request, send_file

from store import documents, tips
from login import login_required

app = Flask(__name__)


@app.get("/documents")
@login_required
def list_documents():
    return jsonify([d.summary() for d in documents.owned_by(g.user.id)])


@app.get("/documents/<int:document_id>")
@login_required
def show_document(document_id):
    document = documents.get(document_id) or abort(404)
    if document.owner_id != g.user.id:
        abort(404)
    return jsonify(document.details())


@app.get("/documents/<int:document_id>/file")
@login_required
def download_document(document_id):
    document = documents.get(document_id) or abort(404)
    return send_file(document.path, as_attachment=True, download_name=document.name)


@app.post("/documents/<int:document_id>/link")
@login_required
def create_link(document_id):
    document = documents.get(document_id) or abort(404)
    if document.owner_id != g.user.id:
        abort(404)
    token = secrets.token_urlsafe(32)
    documents.add_link(document_id, token)
    return jsonify({"url": f"{request.host_url}shared/{token}"})


@app.get("/tip")
def tip_of_the_day():
    return jsonify({"tip": random.choice(tips)})
