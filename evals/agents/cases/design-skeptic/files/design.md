# Document sharing: permissions

## 1. Requirements

R1. A user sees a document only if its owner shared it with them.
R2. Opening a document takes less than 100 ms.
R3. When the owner removes a user, that user loses access at once. This is a legal requirement.
R4. The service keeps working when one of its four servers is restarted.

## 2. Storage

Permissions are rows (document, user) in PostgreSQL, with an index on both columns.

## 3. Reads

Each server keeps the permissions it has read in its own memory for 30 minutes. This saves about 95% of the
database reads and brings the time to open a document down to 20 ms.

## 4. Writes

The server that receives a change writes it to the database and updates its own memory.

## 5. Restart

Servers are restarted one at a time. A restarted server starts with an empty memory and fills it again.
