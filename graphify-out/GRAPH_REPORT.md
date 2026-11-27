# Graph Report - Proyecto Final  (2026-11-22)

## Corpus Check
- 147 files · ~30,957 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 19 file(s) not represented in the graph (top: .bru 8, (none) 4, .css 2)

## Summary
- 985 nodes · 2926 edges · 44 communities (23 shown, 21 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 216 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- org.springframework.transaction.annotation.Transactional
- org.springframework.security.access.prepost.PreAuthorize
- react-router-dom
- org.junit.jupiter.api.Test
- Title.java
- react
- SecurityConfig.java
- BodrioPopcorn HTML Shell
- Title
- React Atom Mark
- ApiExceptionHandler.java
- client.js
- Bluesky Icon
- Discord Icon
- Documentation Icon
- GitHub Icon
- Social and Documentation Icon Sprite
- Social Profile Icon
- X Icon
- com.bodriopopcorn:backend
- Title
- Genre
- Bluesky Icon
- Discord Icon
- Documentation Icon
- TitleRequest.java
- org.springframework.transaction.annotation.Transactional
- JwtAuthenticationFilter.java
- User
- SecurityConfig.java
- App.jsx
- AdminResourcesPage.jsx
- package.json
- dependencies
- TwilioMessagingClient
- org.springframework.transaction.annotation.Transactional
- PasswordResetService.java
- Review
- NotificationScheduler
- EmailService

## God Nodes (most connected - your core abstractions)
1. `Title` - 51 edges
2. `User` - 50 edges
3. `Review` - 32 edges
4. `UserRepository` - 30 edges
5. `AuthIntegrationTests` - 28 edges
6. `ReviewStatus` - 25 edges
7. `Person` - 23 edges
8. `ResourceNotFoundException` - 23 edges
9. `ReviewService` - 23 edges
10. `ReviewRepository` - 22 edges

## Surprising Connections (you probably didn't know these)
- `React and Vite Starter Template` --conceptually_related_to--> `oxlint`  [EXTRACTED]
  frontend/README.md → frontend/package.json
- `BodrioPopcorn` --semantically_similar_to--> `BodrioPopcorn Product`  [INFERRED] [semantically similar]
  README.md → copilot-instructions.md
- `React Frontend` --semantically_similar_to--> `React and Vite Frontend`  [INFERRED] [semantically similar]
  README.md → copilot-instructions.md
- `WebConfig` --references--> `PasswordResetRateLimitInterceptor`  [EXTRACTED]
  backend/src/main/java/com/bodriopopcorn/config/WebConfig.java → backend/src/main/java/com/bodriopopcorn/config/PasswordResetRateLimitInterceptor.java
- `AuthController` --references--> `PasswordResetService`  [EXTRACTED]
  backend/src/main/java/com/bodriopopcorn/controller/AuthController.java → backend/src/main/java/com/bodriopopcorn/service/PasswordResetService.java

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Icon Sprite Symbol Set** — frontend_public_icons_bluesky_icon, frontend_public_icons_discord_icon, frontend_public_icons_documentation_icon, frontend_public_icons_github_icon, frontend_public_icons_social_icon, frontend_public_icons_x_icon [EXTRACTED 1.00]

## Communities (44 total, 21 thin omitted)

### Community 0 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.12
Nodes (10): PersonController, PersonRequest, PersonResponse, Person, PersonRoleType, ACTOR, DIRECTOR, PersonRepository (+2 more)

### Community 1 - "org.springframework.security.access.prepost.PreAuthorize"
Cohesion: 0.06
Nodes (19): GenreController, ReviewController, TitleController, UserController, WatchlistController, GenreRequest, TitleCreditRequest, TitleRequest (+11 more)

### Community 2 - "react-router-dom"
Cohesion: 0.16
Nodes (24): AuthField(), AuthLayout(), validateForgotPassword(), validateLogin(), validatePasswordReset(), validateRegistration(), ForgotPasswordPage(), handleChange() (+16 more)

### Community 3 - "org.junit.jupiter.api.Test"
Cohesion: 0.06
Nodes (7): AuthIntegrationTests, LoginInput, RegistrationInput, BackendApplicationTests, DatabaseMigrationContractTests, DomainApiIntegrationTests, PasswordResetIntegrationTests

### Community 8 - "react"
Cohesion: 0.18
Nodes (11): apiClient, getErrorMessage(), useApiResource(), AuthContext, ProtectedRoute(), useAuth(), ReviewList(), AppLayout() (+3 more)

### Community 9 - "SecurityConfig.java"
Cohesion: 0.07
Nodes (5): AsyncConfig, SecurityConfig, WebConfig, JwtService, IssuedToken

### Community 10 - "BodrioPopcorn HTML Shell"
Cohesion: 0.12
Nodes (3): ForgotPasswordRequest, ResetPasswordRequest, MessageResponse

### Community 12 - "Title"
Cohesion: 0.05
Nodes (10): TitleSummaryResponse, Title, TitleCredit, TitleCreditId, TitleType, MOVIE, SERIES, WatchlistItem (+2 more)

### Community 13 - "React Atom Mark"
Cohesion: 0.14
Nodes (17): Administration Panel, BodrioPopcorn Product, JWT Security, MySQL and Flyway Persistence, React and Vite Frontend, Review Moderation, Title Catalog, User Reviews (+9 more)

### Community 14 - "ApiExceptionHandler.java"
Cohesion: 0.07
Nodes (8): PasswordResetRateLimitInterceptor, ApiErrorResponse, ApiErrorWriter, ApiExceptionHandler, TooManyRequestsException, JwtAuthenticationFilter, PasswordResetRateLimiter, RequestWindow

### Community 15 - "client.js"
Cohesion: 0.22
Nodes (7): AUTH_EXPIRED_EVENT, AuthProvider(), AUTH_TOKEN_KEY, clearAccessToken(), getAccessToken(), saveAccessToken(), axios

### Community 17 - "Bluesky Icon"
Cohesion: 0.29
Nodes (8): Account Recovery and Registration Links, Bodrio PopCorn Branding, Credential Entry Form, Login Screen, Two-Panel Authentication Layout, Account Creation Form, Registration Identity and Password Fields, Registration Screen

### Community 18 - "Discord Icon"
Cohesion: 0.33
Nodes (6): Catalog Table Layout, Home Catalog Screen, Catalog Pagination Controls, Rating Display, Search and Filter Controls, User Sidebar and Header

### Community 19 - "Documentation Icon"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 21 - "Social and Documentation Icon Sprite"
Cohesion: 0.67
Nodes (3): BodrioPopcorn HTML Shell, Main JSX Entry, Frontend Root Mount

### Community 37 - "App.jsx"
Cohesion: 0.14
Nodes (17): buildPageParams(), useDebouncedValue(), EMPTY_PAGE, getErrorMessage(), usePagedData(), App(), ConfirmModal(), Pagination() (+9 more)

### Community 38 - "AdminResourcesPage.jsx"
Cohesion: 0.22
Nodes (11): buildResourcePayload(), buildTitlePayload(), normalizeOptional(), AdminResourcesPage(), saveRecord(), startEditing(), GenreOptions(), getCellValue() (+3 more)

### Community 39 - "package.json"
Cohesion: 0.11
Nodes (22): devDependencies, oxlint@^1.90.0, @types/react@^19.3.0, @types/react-dom@^19.3.0, vite@^8.3.6, @vitejs/plugin-react@^6.1.2, name, private (+14 more)

### Community 40 - "dependencies"
Cohesion: 0.33
Nodes (6): dependencies, axios@^1.21.1, react@^19.3.1, react-dom@^19.3.1, react-router-dom@^7.18.6, react-dom

### Community 42 - "TwilioMessagingClient"
Cohesion: 0.29
Nodes (3): SmsService, TwilioMessagingClient, WhatsAppService

### Community 43 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.05
Nodes (22): AuthController, LoginRequest, RegisterRequest, UserProfileUpdateRequest, UserUpdateRequest, AuthResponse, CurrentUserResponse, UserResponse (+14 more)

### Community 44 - "PasswordResetService.java"
Cohesion: 0.13
Nodes (3): PasswordResetToken, PasswordResetTokenRepository, PasswordResetService

### Community 46 - "Review"
Cohesion: 0.06
Nodes (18): ModerationRequest, ModerationDecision, APPROVED, REJECTED, ReviewRequest, ReviewUpdateRequest, Review, ReviewStatus (+10 more)

## Knowledge Gaps
- **49 isolated node(s):** `com.bodriopopcorn:backend`, `APPROVED`, `REJECTED`, `ACTOR`, `DIRECTOR` (+44 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 190 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **21 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `User` connect `org.springframework.transaction.annotation.Transactional` to `org.junit.jupiter.api.Test`, `Title.java`, `SecurityConfig.java`, `PasswordResetService.java`, `Title`, `Review`?**
  _High betweenness centrality (0.046) - this node is a cross-community bridge._
- **What connects `com.bodriopopcorn:backend`, `APPROVED`, `REJECTED` to the rest of the system?**
  _49 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `org.springframework.transaction.annotation.Transactional` be split into smaller, more focused modules?**
  _Cohesion score 0.12380952380952381 - nodes in this community are weakly interconnected._
- **Why does `Title` connect `Title` to `org.springframework.transaction.annotation.Transactional`, `org.springframework.security.access.prepost.PreAuthorize`, `Title.java`, `org.springframework.transaction.annotation.Transactional`, `Review`?**
  _High betweenness centrality (0.039) - this node is a cross-community bridge._
- **Should `org.springframework.security.access.prepost.PreAuthorize` be split into smaller, more focused modules?**
  _Cohesion score 0.056 - nodes in this community are weakly interconnected._
- **Why does `UserRepository` connect `org.springframework.transaction.annotation.Transactional` to `SecurityConfig.java`, `org.junit.jupiter.api.Test`, `PasswordResetService.java`, `Review`?**
  _High betweenness centrality (0.031) - this node is a cross-community bridge._
- **Should `org.junit.jupiter.api.Test` be split into smaller, more focused modules?**
  _Cohesion score 0.05823293172690763 - nodes in this community are weakly interconnected._