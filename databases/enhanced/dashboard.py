# File:    dashboard.py
# Author:  Jared Reiman
# Date:    December 2026
# Version: 2.0
# Purpose: Grazioso Salvare rescue dog dashboard. Replaces the CS 340 Jupyter
#          notebook. Users log in with their own MongoDB account. Viewers can
#          search the data, and staff can also add, edit, and delete records.
# Run:     python dashboard.py   then open http://127.0.0.1:8050 in a browser

import base64

import dash_leaflet as dl
import plotly.express as px
from dash import Dash, Input, Output, State, ctx, dash_table, dcc, html
from pymongo.errors import OperationFailure, ServerSelectionTimeoutError, WriteError

from CRUD_Python_Module import AnimalShelter

# Rescue type queries (same as CS 340)
WATER_RESCUE_QUERY = {
    "animal_type": "Dog",
    "sex_upon_outcome": "Intact Female",
    "age_upon_outcome_in_weeks": {"$gte": 26, "$lte": 156},
    "breed": {"$in": ["Labrador Retriever Mix", "Chesapeake Bay Retriever", "Newfoundland"]},
}

MOUNTAIN_RESCUE_QUERY = {
    "animal_type": "Dog",
    "sex_upon_outcome": "Intact Male",
    "age_upon_outcome_in_weeks": {"$gte": 26, "$lte": 156},
    "breed": {"$in": ["German Shepherd", "Alaskan Malamute", "Old English Sheepdog",
                      "Siberian Husky", "Rottweiler"]},
}

DISASTER_RESCUE_QUERY = {
    "animal_type": "Dog",
    "sex_upon_outcome": "Intact Male",
    "age_upon_outcome_in_weeks": {"$gte": 20, "$lte": 300},
    "breed": {"$in": ["Doberman Pinscher", "German Shepherd", "Golden Retriever",
                      "Bloodhound", "Rottweiler"]},
}

QUERIES = {
    "Water Rescue": WATER_RESCUE_QUERY,
    "Mountain or Wilderness Rescue": MOUNTAIN_RESCUE_QUERY,
    "Disaster or Individual Tracking": DISASTER_RESCUE_QUERY,
    "Reset": {},
}

COLUMNS = ["rec_num", "animal_id", "name", "animal_type", "breed", "sex_upon_outcome",
           "age_upon_outcome", "color", "outcome_type", "location_lat", "location_long"]

ANIMAL_TYPES = ["Dog", "Cat", "Bird", "Livestock", "Other"]
SEX_OPTIONS = ["Intact Male", "Intact Female", "Neutered Male", "Spayed Female", "Unknown"]

HIDE = {"display": "none"}
SHOW = {"display": "block"}

# The logged-in user's connection (one user at a time, on this computer only)
db = None

with open("Grazioso Salvare Logo.png", "rb") as image:
    encoded_logo = base64.b64encode(image.read()).decode()


# ---------- Layout ----------

def form_row(label, component):
    return html.Div([html.Label(label, style={"display": "inline-block", "width": "170px"}),
                     component], style={"margin": "6px 0"})


login_section = html.Div(id="login-section", children=[
    html.H3("Log In"),
    dcc.Input(id="username", placeholder="Username"),
    html.Br(), html.Br(),
    dcc.Input(id="password", type="password", placeholder="Password"),
    html.Br(), html.Br(),
    html.Button("Log In", id="login-button"),
    html.P(id="login-message", style={"color": "darkred"}),
])

find_tab = dcc.Tab(label="Find Rescue Dogs", value="find", children=[
    html.Br(),
    dcc.RadioItems(id="filter-type", options=list(QUERIES.keys()), value="Reset",
                   labelStyle={"display": "inline-block", "margin": "0 15px 0 0"}),
    html.Hr(),
    dash_table.DataTable(
        id="datatable-id",
        columns=[{"name": col, "id": col} for col in COLUMNS],
        page_size=10,
        row_selectable="single",
        style_table={"overflowX": "auto"},
    ),
    html.Hr(),
    html.Div(style={"display": "flex"}, children=[
        html.Div(id="graph-id", style={"flex": "1"}),
        html.Div(id="map-id", style={"flex": "1"}),
    ]),
])

manage_tab = dcc.Tab(label="Manage Records", value="manage", id="manage-tab", style=HIDE,
                     children=[
    html.P("Load a record to edit or delete it, or fill in the form to add one."),
    form_row("Record #", dcc.Input(id="f-rec-num", type="number", min=1)),
    html.Button("Load", id="load-button"),
    html.Hr(),
    form_row("Animal ID (A123456)", dcc.Input(id="f-animal-id")),
    form_row("Name", dcc.Input(id="f-name")),
    form_row("Animal Type", dcc.Dropdown(id="f-type", options=ANIMAL_TYPES,
                                         style={"width": "200px", "display": "inline-block"})),
    form_row("Breed", dcc.Input(id="f-breed")),
    form_row("Sex", dcc.Dropdown(id="f-sex", options=SEX_OPTIONS,
                                 style={"width": "200px", "display": "inline-block"})),
    form_row("Age (weeks)", dcc.Input(id="f-age", type="number")),
    form_row("Latitude", dcc.Input(id="f-lat", type="number")),
    form_row("Longitude", dcc.Input(id="f-long", type="number")),
    html.Br(),
    html.Button("Add New", id="add-button"),
    html.Button("Save Changes", id="save-button", style={"marginLeft": "10px"}),
    # Asks "Are you sure?" before deleting
    dcc.ConfirmDialogProvider(
        id="confirm-delete",
        message="Are you sure you want to delete this record?",
        children=html.Button("Delete", style={"marginLeft": "10px"}),
    ),
    html.P(id="manage-message", style={"fontWeight": "bold"}),
])

main_section = html.Div(id="main-section", style=HIDE, children=[
    html.P(id="user-label"),
    html.Button("Log Out", id="logout-button"),
    html.Br(), html.Br(),
    dcc.Tabs(id="tabs", value="find", children=[find_tab, manage_tab]),
])

app = Dash(__name__, title="Grazioso Salvare Dashboard")

app.layout = html.Div(style={"margin": "20px", "fontFamily": "Arial"}, children=[
    # Goes up by 1 each time a record changes, so the table reloads
    dcc.Store(id="data-changed", data=0),
    # Logo links to the client's home page (CS 340 spec)
    html.A(html.Img(src=f"data:image/png;base64,{encoded_logo}", style={"height": "100px"}),
           href="https://www.snhu.edu", target="_blank"),
    html.H1("Grazioso Salvare Rescue Dashboard"),
    html.P("Created by Jared Reiman"),
    html.Hr(),
    login_section,
    main_section,
])


# ---------- Login and logout ----------

@app.callback(
    Output("login-section", "style"),
    Output("main-section", "style"),
    Output("manage-tab", "style"),
    Output("tabs", "value"),
    Output("user-label", "children"),
    Output("login-message", "children"),
    Input("login-button", "n_clicks"),
    Input("logout-button", "n_clicks"),
    State("username", "value"),
    State("password", "value"),
    prevent_initial_call=True,
)
def login_logout(login_clicks, logout_clicks, username, password):
    global db

    if ctx.triggered_id == "logout-button":
        db.close()
        db = None
        return SHOW, HIDE, HIDE, "find", "", "You have logged out."

    if not username or not password:
        return SHOW, HIDE, HIDE, "find", "", "Enter a username and password."

    try:
        db = AnimalShelter(username, password)
    except OperationFailure:
        return SHOW, HIDE, HIDE, "find", "", "Login failed. Check your username and password."
    except ServerSelectionTimeoutError:
        return SHOW, HIDE, HIDE, "find", "", "Can't reach MongoDB. Is it running?"

    # Only staff and admin can see the Manage Records tab
    if db.can_edit():
        return HIDE, SHOW, {}, "find", f"Logged in as {username} (can edit records)", ""
    return HIDE, SHOW, HIDE, "find", f"Logged in as {username} (view only)", ""


# ---------- Table, chart, and map ----------

@app.callback(
    Output("datatable-id", "data"),
    Output("datatable-id", "selected_rows"),
    Output("graph-id", "children"),
    Input("filter-type", "value"),
    Input("main-section", "style"),
    Input("data-changed", "data"),
)
def update_dashboard(filter_type, main_style, data_changed):
    if db is None:
        return [], [], []

    query = QUERIES[filter_type]
    records = db.read(query)

    # MongoDB counts the breeds (aggregation pipeline)
    counts = db.breed_counts(query)
    if not counts:
        return records, [], html.P("No animals match this filter.")

    chart = dcc.Graph(figure=px.pie(
        names=[row["_id"] for row in counts],
        values=[row["count"] for row in counts],
        title="Top 10 Breeds",
    ))
    return records, [], chart


@app.callback(
    Output("map-id", "children"),
    Input("datatable-id", "derived_virtual_data"),
    Input("datatable-id", "derived_virtual_selected_rows"),
)
def update_map(rows, selected):
    if not rows:
        return html.P("No animal to show on the map.")

    # Use the selected row, or the first row if none is selected
    animal = rows[selected[0]] if selected else rows[0]
    position = [animal["location_lat"], animal["location_long"]]

    return dl.Map(style={"width": "100%", "height": "450px"}, center=position, zoom=10,
                  children=[
        dl.TileLayer(),
        dl.Marker(position=position, children=[
            dl.Tooltip(animal["breed"]),
            dl.Popup([html.H3(animal.get("name") or "(no name)"), html.P(animal["animal_id"])]),
        ]),
    ])


# ---------- Manage Records (staff only) ----------

@app.callback(
    Output("f-animal-id", "value"),
    Output("f-name", "value"),
    Output("f-type", "value"),
    Output("f-breed", "value"),
    Output("f-sex", "value"),
    Output("f-age", "value"),
    Output("f-lat", "value"),
    Output("f-long", "value"),
    Input("load-button", "n_clicks"),
    State("f-rec-num", "value"),
    prevent_initial_call=True,
)
def load_record(n_clicks, rec_num):
    found = db.read({"rec_num": rec_num}) if db and rec_num else []
    if not found:
        return [None] * 8

    a = found[0]
    return (a["animal_id"], a["name"], a["animal_type"], a["breed"],
            a["sex_upon_outcome"], a["age_upon_outcome_in_weeks"],
            a["location_lat"], a["location_long"])


@app.callback(
    Output("manage-message", "children"),
    Output("data-changed", "data"),
    Input("add-button", "n_clicks"),
    Input("save-button", "n_clicks"),
    Input("confirm-delete", "submit_n_clicks"),
    State("f-rec-num", "value"),
    State("f-animal-id", "value"),
    State("f-name", "value"),
    State("f-type", "value"),
    State("f-breed", "value"),
    State("f-sex", "value"),
    State("f-age", "value"),
    State("f-lat", "value"),
    State("f-long", "value"),
    State("data-changed", "data"),
    prevent_initial_call=True,
)
def change_record(add, save, delete, rec_num, animal_id, name, animal_type, breed,
                  sex, age, lat, long, data_changed):
    if db is None or not db.can_edit():
        return "You don't have permission to change records.", data_changed

    record = {
        "animal_id": animal_id,
        "name": name or "",
        "animal_type": animal_type,
        "breed": breed,
        "sex_upon_outcome": sex,
        "age_upon_outcome_in_weeks": age,
        "location_lat": lat,
        "location_long": long,
    }

    try:
        if ctx.triggered_id == "add-button":
            record["rec_num"] = db.next_rec_num()
            db.create(record)
            return f"Added new animal as record {record['rec_num']}.", data_changed + 1

        if ctx.triggered_id == "save-button":
            if db.update(rec_num, record):
                return f"Saved changes to record {rec_num}.", data_changed + 1
            return "Nothing was changed.", data_changed

        # Delete (only runs after the user clicks OK)
        if db.delete(rec_num):
            return f"Deleted record {rec_num}.", data_changed + 1
        return f"No record found with number {rec_num}.", data_changed

    except WriteError:
        # MongoDB's validation rules rejected the data
        return "The database rejected this record. Check that every field is filled in and valid.", data_changed
    except ValueError as error:
        return str(error), data_changed


if __name__ == "__main__":
    # Only this computer can open it, and error details stay hidden
    app.run(host="127.0.0.1", port=8050, debug=False)
