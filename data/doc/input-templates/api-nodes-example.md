# Example API nodes documentation
This file is intended to serve as an example on how to write API nodes documentation. 
See the [input template](api-nodes-input-template.md) for a detailed description of this format.

## Example group 1
This API node group contains a few example API nodes.

### Examples node
**Path:** `/examples`  
**Description:** Used for retrieving and posting examples. 

**Authorization options:**
- **Reader key**: For reading examples
- **Author key**: For posting examples

**Scope options:**
- `examples`: For posting examples
- `examples.read`: For reading examples

#### GET
Used for listing the available examples

Scope: `examples.read`

**Query params:**
- since: Instant
  - Optional: true
  - Description: Earliest example write-time to include
- limit: Int
  - Optional: true
  - Description: Maximum number of examples to return

**Response:**
- Status codes:
  - 200: Successfully retrieved examples
- Body: Array: Object: 
  - Description: A list of example entries
  - Properties: 
    - id: Int
      - Description: ID of this example
    - name: String
      - Description: Name of this example
    - summary: String
      - Description: Summary of this example
    - created: Instant
      - Description: Time this example was created / written

#### POST
Posts a new example or examples for people to read. Use NDJSON to post multiple examples at once.

**Authorization:** Author key  
**Scope:** `examples`

**Request body options:**
- NewExample
- NDJSON: NewExample

**Response:**
- Status codes:
  - 204: Successfully posted the example(s)
  - 400: Couldn't parse the request body into NewExample instance(s)
- Body: Object: 
  - id: Int
    - Optional: true
    - Description: ID of the posted example. If multiple examples were posted, 
      `ids` will be included instead of this property.
  - ids: Array: Int
    - Optional: true
    - Description: IDs of the posted examples. If a single example was posted, 
      `id` will be included instead of this property.
  - editorToken: String
    - Sensitive: true
    - Description: A secret token that authorizes you to edit these examples

### Example node
**Parent:** [Examples node](#examples-node)  
**Path:** `#parent/{id}`  
**Description:** Used for reading an individual example

**Scope:** `examples.read`

**Path params:**
- id: Int | String
  - Description: ID or name of the targeted example

**Method:** `GET`: Retrieves the example

**Response:**
- Status codes:
  - 200: Successfully retrieved the example
  - 404: Example not found
- Body: [Example](model-types-example.md#example)