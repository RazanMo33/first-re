# Frontend

One page (index.html) in plain HTML, CSS and JavaScript. It talks to the API gateway only.

- With Docker it is served by nginx on http://localhost:3000
- Without Docker, open index.html in a browser or use a static server

The gateway address is the `API` constant at the top of the script in index.html (http://localhost:8080).

What each role sees after logging in:

- MEMBER: books, own borrow requests, own loans (return and renew), own fines
- LIBRARIAN: books (add book, add copy), borrow requests, returns, renewals, fines (record cash payment)
- ADMIN: accounts (create, disable, enable), all fines, daily fine rate

The token is kept in sessionStorage, so closing the tab logs you out.

    docker compose up --build frontend
