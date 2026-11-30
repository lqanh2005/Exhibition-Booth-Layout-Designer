-- Schema version 1 (before lock/note/cost/colour). Fixture for migration tests.
CREATE TABLE booth (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    widthCm INTEGER NOT NULL,
    depthCm INTEGER NOT NULL,
    gridCm INTEGER NOT NULL,
    entranceSide TEXT NOT NULL,
    entranceOffset INTEGER NOT NULL,
    entranceWidth INTEGER NOT NULL,
    clearDepth INTEGER NOT NULL
);

CREATE TABLE equipment_type (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    category TEXT NOT NULL,
    widthCm INTEGER NOT NULL,
    depthCm INTEGER NOT NULL,
    availableQty INTEGER NOT NULL
);

CREATE TABLE placed_item (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    typeId INTEGER NOT NULL REFERENCES equipment_type(id) ON DELETE CASCADE,
    x INTEGER NOT NULL,
    y INTEGER NOT NULL,
    rotation INTEGER NOT NULL
);

CREATE TABLE install_progress (
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    typeId INTEGER NOT NULL REFERENCES equipment_type(id) ON DELETE CASCADE,
    installedQty INTEGER NOT NULL,
    PRIMARY KEY (boothId, typeId)
);

CREATE TABLE layout_version (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    label TEXT NOT NULL,
    createdAt INTEGER NOT NULL,
    snapshot TEXT NOT NULL
);
