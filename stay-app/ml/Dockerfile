FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY catalog.py ./
COPY app ./app
COPY models ./models
ENV PYTHONPATH=/app PYTHONUNBUFFERED=1
EXPOSE 8000
# Render передаёт порт в $PORT
CMD ["sh", "-c", "uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8000}"]
