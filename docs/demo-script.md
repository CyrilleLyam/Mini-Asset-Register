# Demo script (3 minutes)

Before you start: run `docker compose up`, wait for `Seeded 10000 assets` in the log (the first time only), import the Postman collection and run folder **1. Sign in** and **2. Reference data**.

| Time | Do | Say |
|---|---|---|
| 0:00 | Show Swagger UI | "Government institutions record state assets here. A central department approves transfers and disposals and reports on them. There are four roles, checked by the API itself." |
| 0:20 | **Register a vehicle**, then **Search my assets** | "An officer registers an asset for their own institution. The code is generated, and names can be in Khmer. Search, filters and paging work across 10,000 assets." |
| 0:50 | **Upload a document** | "Deeds and photos attach to the asset. Only real PDF and JPG files are accepted, whatever the file is called." |
| 1:05 | **Request a transfer**, then **A second pending request is refused** | "The officer asks to move it. An asset can have only one pending request, even if two arrive at the same moment." |
| 1:30 | **Approve the transfer**, then **The old institution no longer sees it** | "The approver agrees, and ownership moves automatically. The old institution now gets a 404." |
| 1:55 | **Request a disposal**, then **Reject the disposal** | "Disposal by sale, write-off or donation follows the same path. A rejected asset is left unchanged." |
| 2:10 | **Dashboard**, then open the asset export in Excel | "Counts and values by institution and category, with KHR and USD kept separate. Everything exports to Excel." |
| 2:35 | **History of the transferred asset**, then **Officers cannot read the audit log** | "Every change records who, when, and the old and new values. Auditors can read it; officers cannot." |
| 2:50 | Show the README design choices | "It runs with one docker compose up. I'm happy to go into any of these choices." |

## Likely questions

- **Why Argon2 and not bcrypt?** Argon2id is memory-hard, so guessing passwords on GPUs costs much more.
- **How do you stop one institution reading another's data?** The institution comes from the encrypted token, never from the request, and every officer query is filtered by it.
- **What happens if two approvers click at once?** The request row is locked, so one succeeds and the other gets 409.
- **What would you do next?** A web UI, the map, and depreciation reports.
