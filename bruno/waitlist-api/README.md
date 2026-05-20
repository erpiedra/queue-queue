# Queue Waitlist API Bruno Collection

Open this folder in Bruno:

```text
/Users/pedro/Documents/QueueQueue/queue-backend/bruno/waitlist-api
```

Use the `Local` environment.

Variables:

- `baseUrl`: backend URL, defaults to `http://localhost:8080`
- `apiToken`: bearer token, defaults to `dev-token`
- `publicId`: waitlist id used by the signup requests

After creating a waitlist, copy the returned `id` into the `publicId` environment variable to test signup endpoints.

`Delete Waitlist` also uses `publicId` and removes the waitlist plus its signups.
