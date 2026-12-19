# File:    CRUD_Python_Module.py
# Author:  Jared Reiman
# Date:    December 2026
# Version: 2.0
# Purpose: Create, read, update, and delete (CRUD) operations for the Grazioso
#          Salvare animal shelter data in MongoDB. Users log in with their own
#          MongoDB account, and their role decides what they are allowed to do.

import os

from dotenv import load_dotenv
from pymongo import MongoClient

# Connection settings come from the .env file
load_dotenv()

# Only these fields and operators are allowed (blocks NoSQL injection)
ALLOWED_FIELDS = {
    "rec_num", "age_upon_outcome", "animal_id", "animal_type", "breed", "color",
    "date_of_birth", "datetime", "monthyear", "name", "outcome_subtype",
    "outcome_type", "sex_upon_outcome", "location_lat", "location_long",
    "age_upon_outcome_in_weeks",
}

ALLOWED_OPERATORS = {"$in", "$eq", "$gt", "$gte", "$lt", "$lte"}

# Roles that are allowed to add, edit, and delete records
EDITOR_ROLES = {"animalEditor", "root"}


class AnimalShelter:
    def __init__(self, username, password):
        host = os.getenv("MONGO_HOST", "localhost")
        port = int(os.getenv("MONGO_PORT", "27017"))
        db_name = os.getenv("MONGO_DB", "aac")
        collection_name = os.getenv("MONGO_COLLECTION", "animals")

        self.client = MongoClient(host=host, port=port,
                                  username=username, password=password,
                                  authSource="admin", serverSelectionTimeoutMS=5000)

        # Fails right away if the login is wrong, and gets the user's roles
        status = self.client.admin.command("connectionStatus")
        self.roles = {role["role"] for role in status["authInfo"]["authenticatedUserRoles"]}

        self.database = self.client[db_name]
        self.collection = self.database[collection_name]

    def can_edit(self):
        return bool(self.roles & EDITOR_ROLES)

    def close(self):
        self.client.close()

    def _check_fields(self, data):
        if not isinstance(data, dict):
            raise ValueError("Data must be a dictionary.")
        for field in data:
            if field not in ALLOWED_FIELDS:
                raise ValueError(f"Unknown field: {field}")

    def _check_query(self, query):
        self._check_fields(query)
        for value in query.values():
            if isinstance(value, dict):
                for operator in value:
                    if operator not in ALLOWED_OPERATORS:
                        raise ValueError(f"Operator not allowed: {operator}")

    def _check_rec_num(self, rec_num):
        if not isinstance(rec_num, int) or isinstance(rec_num, bool) or rec_num < 1:
            raise ValueError("Record number must be a positive whole number.")

    def create(self, data):
        self._check_fields(data)
        if not data:
            raise ValueError("Nothing to save, the record is empty.")
        result = self.collection.insert_one(dict(data))
        return result.acknowledged

    def read(self, query=None):
        query = query or {}
        self._check_query(query)
        return list(self.collection.find(query, {"_id": False}))

    # Update and delete only change ONE record, by its record number
    def update(self, rec_num, new_values):
        self._check_rec_num(rec_num)
        self._check_fields(new_values)
        if not new_values:
            raise ValueError("Nothing to update.")
        if "rec_num" in new_values:
            raise ValueError("The record number can't be changed.")
        result = self.collection.update_one({"rec_num": rec_num}, {"$set": new_values})
        return result.modified_count

    def delete(self, rec_num):
        self._check_rec_num(rec_num)
        result = self.collection.delete_one({"rec_num": rec_num})
        return result.deleted_count

    def next_rec_num(self):
        last = self.collection.find_one({}, {"rec_num": True}, sort=[("rec_num", -1)])
        return (last["rec_num"] + 1) if last else 1

    # Aggregation pipeline: MongoDB counts the breeds
    def breed_counts(self, query=None, limit=10):
        query = query or {}
        self._check_query(query)
        pipeline = [
            {"$match": query},
            {"$group": {"_id": "$breed", "count": {"$sum": 1}}},
            {"$sort": {"count": -1}},
            {"$limit": limit},
        ]
        return list(self.collection.aggregate(pipeline))
