# API model type documentation
Lists types of models returned by MyApiDoc API.

## Authorization
Description: Describes an authorization requirement for accessing a specific API feature. 
If no tokens nor scopes are listed, access may be granted without authorization 
(review other documentation to see how these cases are handled).

Properties:
- tokens: Array: Object
  - Description: Lists authorization tokens that provide access to the targeted feature. Any one entry may be used.
  - Properties:
    - id: Int
      - Description: ID of this auth token type entry
    - name: String
      - Description: Human-readable name of this token type. E.g. `"API key"`.
    - description: String
      - Optional: true
      - Description: Description of this token's role in this context, if documented.
- scopes: Array: Object
  - Description: Lists authorization scopes required to access the targeted feature. 
    If multiple entries are listed, any one of them may be used (although level of access may vary).
  - Properties:
    - type: String
      - Optional: true
      - Description: If multiple scopes are required at the same time, this contains `"multiple"`; 
        Otherwise this property is omitted.
    - id: Int
      - Optional: true
      - Description ID of this scope (in this documentation). Omitted if multiple scopes are required.
    - name: String
      - Optional: true
      - Description: Name / identifier of this scope. Omitted if multiple scopes are required.
    - required: Array: Object
      - Optional: true
      - Description: If multiple scopes are required at the same time, lists the required scopes here; 
        Otherwise this property is omitted.
      - Properties:
        - id: Int
          - Description: ID of this scope (in this documentation)
        - name: String
          - Description: Name / identifier of this scope
    - description: String
      - Optional: true
      - Description: Description of this scope in this context, if documented.

## Response
Represents a possible response from an API node.

Properties:
- status: Int
  - Description: The returned HTTP status code. E.g. `200`.
- empty: Boolean
  - Optional: true
  - Description: If this response has been documented as always empty, contains `true`; Otherwise omitted.
- description: String
  - Optional: true
  - Description: Description of this response's role, if documented.
- body: Object
  - Optional: true
  - Description: If response body has been documented, describes it here.
  - Properties:
    - type: String
      - Description: The returned data type. E.g. `"Object"`. See [Property.type](#property) for possible values.
    - array: Boolean
      - Optional: true
      - Description: Whether a JSON array is returned, this contains `true`; Otherwise omitted.
    - name: String
      - Optional: true
      - Description: If this body consists of a named model template, includes the name of that template here.
    - description: String
      - Optional: true
      - Description: If this body consists of a described model template, includes the description here.
    - properties: Array: Property
      - Optional: true
      - Description: If this body contains a JSON object or an JSON object array, 
        lists the properties of that object here; Omitted otherwise.

## ModelTemplate
Represents a schema for returned JSON objects.

Properties:
- name: String
  - Optional: true
  - Description: Name of this model type, if specified.
- description: String
  - Optional: true
  - Description: Description of this model type, if documented.
- properties: Array: Property
  - Description: List of properties contained in this model type.
- required: Boolean
  - Optional: true
  - Description: Applicable to individual request bodies only. Contains `true` if an object must be provided.

## Property
Describes a property in a model template or another such context. 
Defines the type and role of accepted and/or received content in a single (JSON object) property.

Properties:
- name: String
  - Description: Name of this property
- type: String
  - Optional: true
  - Description: Data type of this property. If multiple types may be received or returned, 
    this property is omitted and `types` is present instead.
  - Possible values:
    - "String": String / text value
    - "Boolean": Boolean value (true or false)
    - "Int": Integer value
    - "Long": Long / potentially large integer value
    - "Double": Decimal number value
    - "Instant": Timestamp
    - "Duration": A duration of time
    - "Object": A JSON object
    - "Any": Undefined / not documented, any type, a type not present on this list, or indicative of custom processing
- types: Array: String
  - Optional: true
  - Description: If multiple types may be received or returned, lists them here. 
    If only one type is expected, this property is omitted and `type` is present instead. 
    For possible values, see `type`.
- array: Boolean
  - Optional: true
  - Description: If this property always returns a JSON array, this contains `true`; Omitted otherwise.
- mayBeArray: Boolean
  - Optional: true
  - Description: If this property may sometimes contain a JSON array (depending on the context or user preference), 
    this contains `true`; Omitted otherwise.
- optional: Boolean
  - Optional: true
  - Description: If this property is optional (i.e. not necessarily included), this contains `true`; Omitted otherwise.
- sensitive: Boolean
  - Optional: true
  - Description: If this property has been marked to contain sensitive information, this contains `true`; 
    Omitted otherwise. Note: Not all sensitive properties are necessarily marked as sensitive.
- description: String
  - Optional: true
  - Description: A description / documentation of this property, if given.
- possibleValues: Array: Object
  - Optional: true
  - Description: For enumeration-like properties, lists the possible property values here; Omitted otherwise.
  - Properties:
    - value: String
      - Description: A possible property value
    - description: String
      - Optional: true
      - Description: A description of this value, if given.
- properties: Array: Property
  - Optional: true
  - Description: If this property contains a JSON object, lists the properties of that object here; Omitted otherwise.
- examples: Array: Any
  - Optional: true
  - Description: If example values have been documented, lists them here; Omitted otherwise.