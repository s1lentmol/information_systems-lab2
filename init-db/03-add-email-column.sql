-- Add email column
ALTER TABLE persons 
ADD COLUMN IF NOT EXISTS email VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_persons_email ON persons(email);

