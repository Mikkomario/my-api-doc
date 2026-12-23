# MyApiDoc API documentation

## Authorization
Documentation access may be restricted depending on the use-case. 
If you want access to restricted documentation, specify an `Authorization: bearer <token>` header.

## API nodes
Read [API node documentation](my-api-doc-api-nodes.md) for a complete list of served API nodes.

## Example use-case
Here's an example of how to use this API to read API documentation. 
We're going to assume that the default API has been specified.
1. Send `GET /node-groups` to list the accessible [API node categories](my-api-doc-api-nodes.md#node-groups). 
   Review `name` and `description` of each group.
2. Select the group that interests you. Store the `id` of that group.
3. Send `GET /node-groups/{groupId}` to list the [accessible API nodes](my-api-doc-api-nodes.md#documentation-nodes) 
   in that group. Review `name`, `description` and `methods` (`method`, `description`) of each node.
4. Select the node that interests you. Store the `id` of that node.
5. Send `GET /nodes/{nodeId}` to get the [details of that node](my-api-doc-api-nodes.md#api-node-documentation). 
   Review `paths`, to see how to access that node.
6. Select the `methods` entry that interests you and store its `id`. 
   Remember to review the method's `authorization` to see whether that method is accessible in your use-case.
7. Send `GET /method-implementations/{methodId}` and review the 
   [implementation](my-api-doc-api-nodes.md#method-implementation)'s documentation.