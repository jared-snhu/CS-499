# File:    test_crud.py
# Author:  Jared Reiman
# Date:    December 2026
# Version: 1.0
# Purpose: Tests the security and CRUD features of CRUD_Python_Module.py
#          against the real database. Asks for the viewer and staff passwords.

import getpass

from pymongo.errors import OperationFailure, WriteError

from CRUD_Python_Module import AnimalShelter

passed = 0
failed = 0


def check(description, condition):
    global passed, failed
    if condition:
        passed += 1
        print(f"PASS  {description}")
    else:
        failed += 1
        print(f"FAIL  {description}")


# True if action() raises the expected error
def raises(error_type, action):
    try:
        action()
    except error_type:
        return True
    except Exception:
        return False
    return False


print("--- Login tests ---")
check("Wrong password is rejected",
      raises(OperationFailure, lambda: AnimalShelter("aacviewer", "wrong-password")))

viewer = AnimalShelter("aacviewer", getpass.getpass("aacviewer password: "))
staff = AnimalShelter("aacstaff", getpass.getpass("aacstaff password: "))

check("Viewer is NOT allowed to edit", not viewer.can_edit())
check("Staff IS allowed to edit", staff.can_edit())

print("\n--- Read and query safety ---")
dogs = viewer.read({"animal_type": "Dog"})
check(f"Viewer can read records ({len(dogs)} dogs found)", len(dogs) > 0)
check("Unknown field in a query is blocked",
      raises(ValueError, lambda: viewer.read({"password": "x"})))
check("Dangerous $where operator is blocked",
      raises(ValueError, lambda: viewer.read({"name": {"$where": "sleep(1000)"}})))
counts = viewer.breed_counts({"animal_type": "Dog"})
check(f"Aggregation counts breeds (top: {counts[0]['_id']})", len(counts) > 0)

print("\n--- Role-based access ---")
check("Viewer can't delete (blocked by MongoDB)",
      raises(OperationFailure, lambda: viewer.delete(1)))

print("\n--- Create, update, delete as staff ---")
new_num = staff.next_rec_num()
test_animal = {
    "rec_num": new_num, "animal_id": "A999999", "animal_type": "Dog",
    "breed": "Test Breed", "name": "Testy", "sex_upon_outcome": "Intact Female",
    "outcome_type": "", "age_upon_outcome_in_weeks": 52.0,
    "location_lat": 30.5, "location_long": -97.5,
}
check("Staff can create a record", staff.create(test_animal))
check("Staff can update one record", staff.update(new_num, {"name": "Testy Two"}) == 1)
check("The record number can't be changed",
      raises(ValueError, lambda: staff.update(new_num, {"rec_num": 1})))
check("Delete with no record number is blocked",
      raises(ValueError, lambda: staff.delete(None)))
check("Staff can delete exactly one record", staff.delete(new_num) == 1)

print("\n--- Database-level validation ---")
bad_animal = dict(test_animal, rec_num=new_num, age_upon_outcome_in_weeks=-5.0)
check("MongoDB rejects a negative age",
      raises(WriteError, lambda: staff.create(bad_animal)))
bad_animal = dict(test_animal, rec_num=new_num, animal_type="Dragon")
check("MongoDB rejects an unknown animal type",
      raises(WriteError, lambda: staff.create(bad_animal)))

viewer.close()
staff.close()
print(f"\n{passed} passed, {failed} failed")
