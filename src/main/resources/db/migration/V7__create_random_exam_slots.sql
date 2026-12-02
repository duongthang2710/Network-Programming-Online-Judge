CREATE TABLE exam_template_random_slot (
    template_id UUID NOT NULL REFERENCES exam_template(id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position > 0),
    protocol_family VARCHAR(20),
    protocol_type VARCHAR(40),
    points INTEGER NOT NULL CHECK (points > 0),
    PRIMARY KEY (template_id, position)
);

ALTER TABLE exam_session_item
    ADD CONSTRAINT uq_exam_session_question UNIQUE (session_id, question_version_id);
