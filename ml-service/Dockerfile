FROM python:3.11-slim

WORKDIR /app

# Install Python dependencies first (cached Docker layer)
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Copy training and serving code
COPY train_model.py app.py ./

# Train and persist model/fraud_model.pkl inside the image
RUN python train_model.py

EXPOSE 8000

CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "8000"]
