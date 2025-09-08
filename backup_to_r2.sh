#!/bin/bash

# ===============================================
# MySQL to Cloudflare R2 Backup Script
# ===============================================

# -----------------------------------------------
# CONFIGURATION
# Update these variables with your specific details.
# -----------------------------------------------

# Database credentials
DB_NAME="${MYSQL_DATABASE}"
DB_USER="root"
DB_PASS="${MYSQL_ROOT_PASSWORD}"
# Note: Get this from your .env file
DB_PORT="${MYSQL_PORT}"

# R2 bucket details
# R2 uses the S3 API, so we use AWS CLI.
R2_BUCKET_NAME="dbbackup"
R2_ENDPOINT_URL="https://0adb5c9b645d9d2dd5b7afa743038bbe.r2.cloudflarestorage.com"
# Your AWS credentials should be set up globally (see instructions below)

# File and path details
BACKUP_DIR="/tmp/db_backups"
TIMESTAMP=$(date +"%Y-%m-%d-%H%M")
BACKUP_FILE="${DB_NAME}-${TIMESTAMP}.sql.gz"

# -----------------------------------------------
# EXECUTION
# You should not need to edit anything below this line.
# -----------------------------------------------

# Create backup directory if it doesn't exist
mkdir -p "${BACKUP_DIR}"

# 1. Create a compressed database dump
echo "Dumping database '${DB_NAME}'..."
mysqldump --user="${DB_USER}" --password="${DB_PASS}" --host="127.0.0.1" --port="${DB_PORT}" "${DB_NAME}" | gzip > "${BACKUP_DIR}/${BACKUP_FILE}"

if [ $? -ne 0 ]; then
  echo "Error: mysqldump failed. Exiting."
  exit 1
fi

echo "Database dump created: ${BACKUP_FILE}"

# 2. Upload the compressed backup to Cloudflare R2 using the S3 API
echo "Uploading '${BACKUP_FILE}' to R2 bucket '${R2_BUCKET_NAME}'..."
aws s3 cp "${BACKUP_DIR}/${BACKUP_FILE}" "s3://${R2_BUCKET_NAME}/${BACKUP_FILE}" --endpoint-url "${R2_ENDPOINT_URL}" --region "us-east-1"

if [ $? -ne 0 ]; then
  echo "Error: AWS CLI upload failed. Please check your credentials and bucket details."
  exit 1
fi

echo "Upload successful."

# 3. Clean up the local backup file
echo "Cleaning up local backup file..."
rm "${BACKUP_DIR}/${BACKUP_FILE}"

echo "Backup process complete."

