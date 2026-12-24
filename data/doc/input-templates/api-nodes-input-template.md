# Example API nodes documentation
This first section of the document is not parsed, and may be used for giving general instruction 
for the human (or agent) reader.

Node groups are listed at header level 2. 
API nodes are listed at header level 3. 
Header names are converted into API node / node-group names.

All **bold** and *italic* formatting is ignored by the parser, and may be freely used to highlight elements 
for human readers.  
Links are also ignored.

Replace elements within `{{ ... }}` with your own content. 
Remove elements / lines / sections that don't apply.

Review the [example](api-nodes-example.md) if needed.

## {{ Name of this API node group }}
{{ This node group's description.  
May span multiple lines. All content until the next header is parsed and included. }}

### {{ Name of this API node }}
Parent: {{ Name of the node that appears directly above this node on the path, if applicable }}  
Path: {{ Path to this node, relative to its parent, or the root node if it has no parent. 
       May include path parameters. E.g. `/features/{category}/examples` }}  
Description: {{ Description of this node for the documentation. Optional. }}

Path params:
- {{ First path parameter listed in `Path:`, if applicable. Follow the [Property Template](property-template.md) }}
- {{ More path parameters, if applicable. }}

Authorization: {{ Token type required for accessing this node. Optional. 
                If omitted, authorization is inherited from the parent node. 
                If multiple alternatives apply, use `Authorization options` instead. }}

Authorization options:
- {{ Name of the first accepted token type }}: {{ Description of this token type / use-case. Optional. }}
- {{ Name of the second accepted token type }}: {{ Description of this token type / use-case. Optional. }}

Scope: {{ Access scope required for accessing this node. Optional. 
        If omitted, authorization is inherited from the parent node.
        If multiple alternatives apply, use `Scope options` instead. }}

Scope options:
- `{{ Name of the first accepted scope }}`: {{ Description of this scope / use-case. Optional. }}
  - {{ Extended scope description. Optional. }}
- `{{ Name of the second accepted scope }}` AND `{{ Name of the scope required with the second accepted scope. Optional. }}`
  - {{ Description of this combo / use-case. Optional. }}

Method: {{ The singular HTTP method supported by this node. Optional. 
           If multiple methods are supported, use method headers (level 4) instead. }}: {{ Description of this method's function. }}

#### {{ Implemented HTTP method. Optional. If only a single method is supported, replace with a `Method: ...` line instead }}
{{ Description of this method's function. Optional. Include only when using method headers. }}

{{ If this method requires authorization other than what's defined above (or in the parent node), 
   add `Authorization`, `Authorization options`, `Scope` and/or `Scope options`, as needed. 
   The syntax is identical to that above. }}

Query params:
- {{ An accepted query parameter. Optional. Follow the [Property Template](property-template.md) }}
- {{ More query parameters. Optional. }}

Request body: {{ Data type of the required request body. Optional. 
                 If multiple alternative body formats are supported, use `Request body options` instead. 
                 If no request body is received, omit both. }}
- {{ If accepting an `Object` type body, list the accepted properties here. 
     Follow the [Property Template](property-template.md). Optional. }}

Request body options:
- {{ Custom Content-Type, `NDJSON` or `CSV`, if `application/json` is not expected. }}: {{ Accepted data type }}
  - {{ If accepting an `Object` type body, list the accepted properties here. 
       Follow the [Property Template](property-template.md). Optional. }}
- {{ If the request body is optional, add `Empty` as an option }}

Response:
- Status codes:
  - {{ Returned HTTP status code }}: {{ Description of this response. Optional. }}
  - {{ Another possibly returned HTTP status code. Optional. }}: {{ Description of this response. Optional. }}
- Body: {{ Data type of the response body, or `Empty`. Optional. 
           `Body` is applied to the first successful status code, or the first status entry if none of them are 2XX. }}
  - Description: {{ Description of this response body. Optional. }}
  - Properties:
    - {{ If specifying an Object type body, you can list its properties here. 
         Alternatively, properties may be listed directly under `Body`. Optional. }}
  - {{ Instead of listing properties under `Properties`, you can list them here if you want. Optional. }}