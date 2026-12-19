# Grazioso Salvare Animal Rescue Dashboard (Enhanced)

A Python dashboard for the Austin Animal Center data, stored in MongoDB. Users log in with their own MongoDB account. Viewers can search the data, and staff can also add, edit, and delete records.

## Files

| File | What it does |
|---|---|
| `setup_database.py` | Loads the CSV into MongoDB and sets up validation rules, indexes, the staff role, and the user accounts |
| `CRUD_Python_Module.py` | The `AnimalShelter` class used to log in, read, create, update, and delete records |
| `dashboard.py` | The Dash web dashboard |
| `test_crud.py` | 15 tests for the CRUD module |
| `aac_shelter_outcomes.csv` | The animal shelter data |

## Requirements

- MongoDB Community Server 8.x running locally on port 27017
- Python 3.11 or newer
- Python packages: `pip install pymongo dash dash-leaflet pandas plotly python-dotenv`

## Setup

1. Create a file named `.env` in this folder (it is not uploaded to GitHub):
   ```
   MONGO_HOST=localhost
   MONGO_PORT=27017
   MONGO_DB=aac
   MONGO_COLLECTION=animals
   ```
2. Before turning on logins, run `python setup_database.py`. It asks you to choose passwords for the `aacadmin`, `aacstaff`, and `aacviewer` accounts.
3. Turn on MongoDB logins by adding this to `mongod.cfg`, then restart the MongoDB service:
   ```
   security:
     authorization: enabled
   ```
4. Optional: run `python test_crud.py` to check everything works. It should end with `15 passed, 0 failed`.

## Running the dashboard

1. Run `python dashboard.py`.
2. Open http://127.0.0.1:8050 in a browser.
3. Log in as `aacviewer` to search, or as `aacstaff` to also manage records.

No passwords are stored in the code or in this repository.
