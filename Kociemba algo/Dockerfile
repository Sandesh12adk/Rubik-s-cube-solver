# Use a slim Python image
FROM python:3.10-slim

# Install system dependencies for building C extensions
RUN apt-get update && apt-get install -y \
    build-essential \
    gcc \
    python3-dev \
    && rm -rf /var/lib/apt/lists/*

# Set working directory
WORKDIR /app

# Copy your solver.py
COPY solver.py .

# Install Python dependencies
RUN pip install --no-cache-dir --upgrade pip
RUN pip install --no-cache-dir flask kociemba

# Default command
CMD ["python", "solver.py"]
