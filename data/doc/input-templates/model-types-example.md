# Example model types
This file contains a few examples for writing custom model types.

## Example
An example posted by a user.

Properties:
- id: Int
  - Description: Unique ID of this example
- name: String
  - Description: Name of this example
- summary: String
  - Description: A short summary of this example's content
- text: String
  - Description: This example's text content
- comments: Array: [Comment](#comment)
  - Description: Comments left on this example
- created: Instant
  - Description: Timestamp of this example's creation

## Comment
Represents a comment left by a user.

Properties:
- id: Int
  - Description: Unique ID of this comment
- senderId: Int
  - Description: ID of the user who left this comment
- text: String
  - Description: Text content of this comment
- created: Instant
  - Description: Timestamp of this comment's creation