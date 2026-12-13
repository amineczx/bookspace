-- start_at and end_at are local times of the venue (app.timezone).
CREATE TABLE bookings (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id      BIGINT       NOT NULL REFERENCES rooms (id),
    user_id      BIGINT       NOT NULL REFERENCES users (id),
    title        VARCHAR(150) NOT NULL,
    start_at     TIMESTAMP    NOT NULL,
    end_at       TIMESTAMP    NOT NULL,
    participants INTEGER      NOT NULL CHECK (participants > 0),
    status       VARCHAR(20)  NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED', 'PENDING')),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (end_at > start_at)
);

CREATE INDEX idx_bookings_room_period ON bookings (room_id, start_at, end_at);
CREATE INDEX idx_bookings_user ON bookings (user_id);
