from flask import Flask, request, jsonify
import kociemba

app = Flask(__name__)

@app.route('/solve', methods=['POST'])
def solve():
    cube = request.json.get("cube")
    try:
        solution = kociemba.solve(cube)
        return jsonify({"solution": solution})
    except Exception as e:
        return jsonify({"error": str(e)}), 400

app.run(host="0.0.0.0", port=5000)
