# File:    setup_database.py
# Author:  Jared Reiman
# Date:    December 2026
# Version: 1.0
# Purpose: One-time setup for the Grazioso Salvare database. Loads the shelter
#          data, adds database-level validation rules and indexes, and creates
#          the user accounts and roles. Run this BEFORE turning on MongoDB
#          authentication.

import csv
import getpass
import os

from dotenv import load_dotenv
from pymongo import ASCENDING, MongoClient

# Connection settings come from the .env file
load_dotenv()
HOST = os.getenv("MONGO_HOST", "localhost")
PORT = int(os.getenv("MONGO_PORT", "27017"))
DB_NAME = os.getenv("MONGO_DB", "aac")
COLLECTION_NAME = os.getenv("MONGO_COLLECTION", "animals")

CSV_FILE = "aac_shelter_outcomes.csv"

ANIMAL_TYPES = ["Dog", "Cat", "Other", "Bird", "Livestock"]
SEX_TYPES = ["Intact Male", "Intact Female", "Neutered Male", "Spayed Female", "Unknown"]

# MongoDB rejects any record that breaks these rules
VALIDATOR = {
    "$jsonSchema": {
        "bsonType": "object",
        "required": ["rec_num", "animal_id", "animal_type", "breed", "sex_upon_outcome",
                     "age_upon_outcome_in_weeks", "location_lat", "location_long"],
        "properties": {
            "rec_num": {"bsonType": "int", "minimum": 1},
            "animal_id": {"bsonType": "string", "pattern": "^A[0-9]{6}$"},
            "animal_type": {"enum": ANIMAL_TYPES},
            "breed": {"bsonType": "string", "minLength": 1, "maxLength": 100},
            "name": {"bsonType": "string", "maxLength": 50},
            "sex_upon_outcome": {"enum": SEX_TYPES},
            "outcome_type": {"bsonType": "string"},
            "age_upon_outcome_in_weeks": {"bsonType": ["double", "int"], "minimum": 0},
            "location_lat": {"bsonType": ["double", "int"], "minimum": -90, "maximum": 90},
            "location_long": {"bsonType": ["double", "int"], "minimum": -180, "maximum": 180},
        },
    }
}


def ask_password(username):
    while True:
        password = getpass.getpass(f"New password for {username}: ")
        confirm = getpass.getpass(f"Confirm password for {username}: ")
        if len(password) < 8:
            print("Password must be at least 8 characters.")
        elif password != confirm:
            print("Passwords do not match.")
        else:
            return password


def load_records():
    records = []
    skipped = 0
    with open(CSV_FILE, newline="", encoding="utf-8") as file:
        for row in csv.DictReader(file):
            record = {
                "rec_num": int(row[""]),
                "age_upon_outcome": row["age_upon_outcome"],
                "animal_id": row["animal_id"],
                "animal_type": row["animal_type"],
                "breed": row["breed"],
                "color": row["color"],
                "date_of_birth": row["date_of_birth"],
                "datetime": row["datetime"],
                "monthyear": row["monthyear"],
                "name": row["name"],
                "outcome_subtype": row["outcome_subtype"],
                "outcome_type": row["outcome_type"],
                "sex_upon_outcome": row["sex_upon_outcome"],
                "location_lat": float(row["location_lat"]),
                "location_long": float(row["location_long"]),
                "age_upon_outcome_in_weeks": float(row["age_upon_outcome_in_weeks"]),
            }
            # Skip bad data (one record has a negative age)
            if record["age_upon_outcome_in_weeks"] < 0:
                print(f"Skipped record {record['rec_num']} ({record['animal_id']}): negative age.")
                skipped += 1
                continue
            records.append(record)
    return records, skipped


def create_collection(db):
    if COLLECTION_NAME in db.list_collection_names():
        db.drop_collection(COLLECTION_NAME)
    db.create_collection(COLLECTION_NAME, validator=VALIDATOR,
                         validationLevel="strict", validationAction="error")
    return db[COLLECTION_NAME]


def create_indexes(collection):
    collection.create_index(
        [("animal_type", ASCENDING), ("sex_upon_outcome", ASCENDING),
         ("breed", ASCENDING), ("age_upon_outcome_in_weeks", ASCENDING)],
        name="rescue_filter_idx")
    collection.create_index("rec_num", unique=True, name="rec_num_unique")
    collection.create_index("animal_id", name="animal_id_idx")


# Staff role: can only find, add, edit, and delete animals
def create_role(admin_db):
    privileges = [{"resource": {"db": DB_NAME, "collection": COLLECTION_NAME},
                   "actions": ["find", "insert", "update", "remove"]}]
    if admin_db.command("rolesInfo", "animalEditor")["roles"]:
        admin_db.command("updateRole", "animalEditor", privileges=privileges, roles=[])
    else:
        admin_db.command("createRole", "animalEditor", privileges=privileges, roles=[])


def create_user(admin_db, username, roles):
    password = ask_password(username)
    if admin_db.command("usersInfo", username)["users"]:
        admin_db.command("updateUser", username, pwd=password, roles=roles)
        print(f"Updated user {username}.")
    else:
        admin_db.command("createUser", username, pwd=password, roles=roles)
        print(f"Created user {username}.")


def main():
    client = MongoClient(HOST, PORT)
    db = client[DB_NAME]
    admin_db = client["admin"]

    print(f"This will replace the '{COLLECTION_NAME}' collection in '{DB_NAME}'.")
    if input("Continue? (y/n): ").strip().lower() != "y":
        print("Setup cancelled.")
        return

    records, skipped = load_records()
    collection = create_collection(db)
    collection.insert_many(records)
    print(f"Loaded {len(records)} records ({skipped} skipped).")

    create_indexes(collection)
    print("Indexes created.")

    create_role(admin_db)
    create_user(admin_db, "aacadmin", [{"role": "root", "db": "admin"}])
    create_user(admin_db, "aacstaff", [{"role": "animalEditor", "db": "admin"}])
    create_user(admin_db, "aacviewer", [{"role": "read", "db": DB_NAME}])

    print("\nSetup complete. Next, turn on authentication in mongod.cfg.")
    client.close()


if __name__ == "__main__":
    main()
