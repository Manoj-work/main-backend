import os
import time
from pymongo import MongoClient
from pymongo.errors import ConnectionFailure
from dotenv import load_dotenv

# Load environment variables from the right .env file
env = os.getenv("ENV", "default")

if env == "qa":
    load_dotenv(".env.qa")
elif env == "dev":
    load_dotenv(".env.dev")
else:
    load_dotenv(".env")  # default fallback


# Read the values from environment variables
MONGO_URI = os.getenv("MONGO_URI")
DB_NAME = os.getenv("DB_NAME")

def get_database_connection():
    max_retries = 3
    retry_delay = 2  # seconds

    for attempt in range(max_retries):
        try:
            # Connect using the URI from the .env file
            client = MongoClient(
                MONGO_URI,
                serverSelectionTimeoutMS=5000,
                connectTimeoutMS=5000,
                socketTimeoutMS=5000
            )

            # Test connection
            client.admin.command('ping')
            print("Successfully connected to MongoDB!")

            # Get the database from env
            db = client[DB_NAME]

            # Get a collection (example: 'Registered-Users')
            users_col = db["Registered-Users"]

            return users_col

        except ConnectionFailure as e:
            if attempt < max_retries - 1:
                print(f"Connection attempt {attempt + 1} failed. Retrying in {retry_delay} seconds...")
                time.sleep(retry_delay)
            else:
                print(f"Failed to connect to MongoDB after {max_retries} attempts")
                raise e

# Initialize collection
users_col = get_database_connection()
