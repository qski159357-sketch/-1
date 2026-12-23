FROM python:3.10-slim
WORKDIR /export/data/glm/ChatGLM-6B
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY api.py .
EXPOSE 8000
CMD ["python", "api.py"]
