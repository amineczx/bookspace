CREATE TABLE rooms (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    capacity    INTEGER      NOT NULL CHECK (capacity > 0),
    floor       INTEGER      NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE room_equipment (
    room_id   BIGINT      NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    equipment VARCHAR(30) NOT NULL,
    PRIMARY KEY (room_id, equipment)
);
