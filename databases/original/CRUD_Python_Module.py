# Example Python Code to Insert a Document 

from pymongo import MongoClient 
from bson.objectid import ObjectId 

class AnimalShelter(object): 
    """ CRUD operations for Animal collection in MongoDB """ 

    def __init__(self, username, password, host, port, database, collection): 
        # Initializing the MongoClient. This helps to access the MongoDB 
        # databases and collections. This is hard-wired to use the aac 
        # database, the animals collection, and the aac user. 
        # 
        # You must edit the password below for your environment. 
        # 
        # Connection Variables 
        # 
        USER = username
        PASS = password
        HOST = host
        PORT = port
        DB = database
        COL = collection 
        # 
        # Initialize Connection 
        # 
        self.client = MongoClient('mongodb://%s:%s@%s:%d' % (USER,PASS,HOST,PORT)) 
        self.database = self.client['%s' % (DB)] 
        self.collection = self.database['%s' % (COL)] 

    # Create a method to return the next available record number for use in the create method
            
    # Create Method
    def create(self, data):
        if data is not None:
            try:
                self.database.animals.insert_one(data)  # data must be a dictionary
                return True
            except Exception as e:
                print(f"Insert error: {e}")
                return False
        else:
            raise Exception("Nothing to save, because data parameter is empty")

    # Read Method
    def read(self, criteria=None):
        if criteria is not None:
            try:
                data = self.database.animals.find(criteria, {"_id": False})
                return list(data)
            except Exception as e:
                print(f"Query error: {e}")
                return []
        else:
            try:
                data = self.database.animals.find({}, {"_id": False})
                return list(data)
            except Exception as e:
                print(f"Query error: {e}")
                return []

    # Update Method
    def update(self, filter_data, update_data):
        if filter_data is not None and update_data is not None:
            try:
                result = self.database.animals.update_many(filter_data, update_data)
                return result.modified_count
            except Exception as e:
                print(f"Update error: {e}")
                return 0
        else:
            raise Exception("Filter and update data parameters cannot be empty")
        
    # Delete Method
    def delete(self, filter_data):
        if filter_data is not None:
            try:
                result = self.database.animals.delete_many(filter_data)
                return result.deleted_count
            except Exception as e:
                print(f"Delete error: {e}")
                return 0
        else:
            raise Exception("Filter data parameter cannot be empty")