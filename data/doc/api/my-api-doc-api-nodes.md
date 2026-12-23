# MyApiDoc - API nodes documentation
Documents all API nodes served by MyApiDoc API.

## Documentation nodes
These API nodes provide access to API documentation.

### APIs
Path: `/apis`  
Description: Lists all documented APIs.

Method: `GET`: Lists the documented APIs.

Response:
- Status codes:
  - 200: Success
- Body: Array: Object:
  - Properties:
    - id: Int
      - Description: ID of this API
    - name: String
      - Description: Name of this API
    - default: Boolean
      - Description: Whether this is the default API, accessible via the `/nodes` and `/node-groups` nodes

### Node groups
Path: `/node-groups` or `/apis/{api}/node-groups`  
Description: Lists all API node groups under a specific API. `/node-groups` targets the default API.

Path params:
- api: Int | String
  - Description: ID or name of the targeted API. 
    When targeting an API name, non-letters and case differences are ignored.

Method: `GET`: Lists the API node groups. 
             Only lists API node groups that contain at least one accessible node using the current authorization level.

Response:
- Status codes:
  - 200: Success
- Body: Array: Object:
  - Properties:
    - id: Int
      - Description: ID of this API node group
    - name: String
      - Description: Name of this API node group
    - description: String
      - Optional: true
      - Description: Description of this API node group, if documented.
    
### Node group
Parent: [Node groups](#node-groups)  
Path: `#parent/{group}`  
Description: Represents an individual API node group

Path params:
- group: Int | String
  - Description: ID or name of the targeted API node group. 
    When targeting a group name, non-letters and case differences are ignored. 
    Partial matches are also supported, but they must not be ambiguous (i.e. match multiple groups inside the same API). 
    If no default API has been defined, and no API is specified on the path, ID targeting must be used.

Method: `GET`: Returns group information and lists all accessible group nodes. 
             Only lists nodes accessible using the current authorization level.

Response:
- Status codes: 
  - 200: Success
  - 404: Group not found
- Body: Object: 
  - Properties:
    - id: Int
      - Description: ID of this API node group
    - name: String
      - Description: Name of this API node group
    - description: String
      - Optional: true
      - Description: Description of this API node group, if documented.
    - nodes: Array: Object
      - Description: A list of accessible nodes in this API node group
      - Properties:
        - id: Int
          - Description: ID of this API node
        - name: String
          - Description: Name of this API node
        - description: String
          - Optional: true
          - Description: Description of this API node, if documented.
        - methods: Array: Object
          - Description: A list of methods implemented in this API node. 
            Only lists methods accessible using the current authorization level.
          - Properties:
            - method: String
              - Description: Name of the supported HTTP method. E.g. `"GET"`, `"POST"`, `"PUT"`, `"DELETE"` or `"PATCH"`.
            - id: Int
              - Description: ID of this implementation
            - description: String
              - Optional: true
              - Description: Description of this implementation, if documented.

### API node documentation
Path: `/nodes/{node}` or `/apis/{api}/nodes/{node}  `
Description: Represents an individual API node's documentation

Path params:
- api: Int | String
  - Description: ID or name of the targeted API. 
    When targeting an API name, non-letters and case differences are ignored.
- node: Int | String
  - Description: ID or name of the targeted API node. 
    When targeting an API node name, non-letters and case differences are ignored. 
    Partial node names are also accepted, but must match unique nodes.

Method: `GET`: Describes this API node and lists its accessible methods

Response:
- Status codes:
  - 200: Success
  - 401: The current authorization level does not allow access to this API node
  - 404: Couldn't resolve the path parameters
- Body: Object: 
  - Properties:
    - id: Int
      - Description: ID of this API node
    - groupId: Int
      - Description: ID of the group this API node belongs to
    - name: String
      - Description: Name of this API node
    - description: String
      - Optional: true
      - Description: Description of this API node, if documented
    - paths: Array: Object
      - Description: Request paths supported by this node. Always contains at least one path.
      - Properties:
        - absolute: String
          - Description: Absolute path that leads to this node. May contain path parameters. E.g. `"/nodes/example"`.
        - params: Array: Property
          - Description: Applicable path parameters.
    - methods: Array: Object
      - Description: Lists the methods supported by this API node. 
        Only lists methods accessible using the current authentication level.
      - Properties:
        - id: Int
          - Description: ID of this implementation
        - method: String
          - Description: The implemented HTTP method. E.g. `"GET"` or `"POST"`.
        - authorization: Authorization
        - description: String
          - Optional: true
          - Description: Description of this method's function, if documented.

### Method implementation
Path: `/method-implementations/{implementationId}` or `/nodes/{node}/{method}` or `/apis/{api}/nodes/{node}/{method}`  
Description: Used for retrieving the documentation of a single API node method implementation.

Path params:
- api: Int | String
  - Description: ID or name of the targeted API. 
    When targeting an API name, non-letters and case differences are ignored.
- node: Int | String
  - Description: ID or name of the targeted API node. 
    When targeting an API node name, non-letters and case differences are ignored. 
    Partial node names are also accepted, but must match unique nodes.
- implementationId: Int
  - Description: ID of the targeted API node method implementation
- method: String
  - Description: Name of the targeted HTTP method. E.g. `"GET"`.

Method: `GET`: Retrieves this implementation's documentation

Response:
- Status codes:
  - 200: Success
  - 401: This implementation is not accessible with the current authorization level.
  - 404: Couldn't resolve path parameters
- Body: Object: 
  - Properties:
    - id: Int
      - Description: ID of this method implementation
    - method: String
      - Description: The implemented HTTP method. E.g. `"GET"`.
    - authorization: [Authorization](api-models.md#authorization)
    - description: String
      - Optional: true
      - Description: Description of this implementation, if documented.
    - queryParams: Array: [Property](api-models.md#property)
      - Optional: true
      - Description: Lists the accepted query parameters. Omitted if no query parameters are accepted.
    - requestBody: [ModelTemplate](api-models.md#modeltemplate)
      - Optional: true
      - Description: Describes the accepted request body. Omitted if no request body is accepted, 
        or if multiple alternatives apply (in which case requestBodyOptions is present instead).
    - requestBodyOptions: Array: [ModelTemplate](api-models.md#modeltemplate)
      - Optional: true
      - Description: Lists the accepted request body options. Omitted if less than 2 request body options are accepted.
    - requiresRequestBody: Boolean
      - Optional: true
      - Description: Whether a request body must be provided. Only present if requestBodyOptions is present.
    - response: [Response](api-models.md#response)
      - Optional: true
      - Description: Describes the response generated by this implementation. 
        If this implementation can yield multiple response statuses, this property is omitted and 
        responses is present instead.
    - responses: Array: [Response](api-models.md#response)
      - Optional: true
      - Description: Lists the different types of responses generated by this implementation. 
        If only one response status has been documented, this property is omitted and response is present instead.