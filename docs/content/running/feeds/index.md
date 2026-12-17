---
title: Feeds
description: Post releases, pull requests, pushes and news from GitHub, Forgejo, Modrinth and news feeds into your channels.
---

Feeds posts what happens elsewhere into your channels: a release on GitHub, a pull request merged on Forgejo, a new version on Modrinth, an article in a news feed. You set it up with routes that say which events go to which channel, and how they are posted. Where an event comes from is a source, each a plugin of its own beside Feeds:

```text
plugins/
  plugin-feeds.jar           routes events to channels
  plugin-feeds-github.jar    a GitHub App's webhooks
  plugin-feeds-forgejo.jar   Forgejo's webhooks
  plugin-feeds-modrinth.jar  new versions of Modrinth projects, looked at every 30 minutes
  plugin-feeds-rss.jar       entries of RSS and Atom feeds, looked at every 30 minutes
```

Add Feeds and the sources you use. GitHub and Forgejo send their events to Yui, so they need Yui's [web endpoint](#receiving-webhooks); Modrinth and news feeds are looked at by Yui and need nothing more.

## Routes

Routes are the files in `plugins/feeds/routes/`. Split them into as many files and subfolders as you like and name them as you like: Yui reads them all, each file a list of routes by name.

```yaml
# plugins/feeds/routes/releases.yml
identica:
  when:
    - feeds:project: [whereareiam/Identica]
  events: [release.published]
  channel: announcements
  look: announcement
  mention: identica
releases:
  when:
    - feeds:visibility: public
  events: [release]
  channel: announcements
```

```yaml
# plugins/feeds/routes/development.yml
reviews:
  when:
    - feeds:project: ["whereareiam/*"]
  events: [pull_request.merged, pull_request.changes_requested]
  channel: development
development:
  events: [push, pull_request, issue, comment, workflow_failed]
  channel: development
  as: service
stars:
  events: [star, fork]
  channel: development
  digest: 1d
```

`plugins/feeds/settings.yml` holds whose events nobody reads, and the colours of the posts (see [What posts look like](#what-posts-look-like)):

```yaml
# plugins/feeds/settings.yml
ignored-senders: ["dependabot[bot]", "renovate[bot]", "github-actions[bot]"]
colors:
  push: "#2F81F7"
  closed-issue: "#8250DF"
  released: "#3FB950"
  merged: "#A371F7"
  failed: "#F85149"
```

| Setting | Means | Default |
| --- | --- | --- |
| `events` | The events the route takes: a kind, which takes its every action, or `kind.action` for one action. | required |
| `channel` | Where it posts, an [Atlas](../atlas/index.md) name or an id. | required |
| `when` | Conditions about the event, all of which hold for the route to take it. | every event |
| `digest` | For stars, forks and watches: sum them up for this long, then post them at once. | each is posted |
| `look` | How the route posts: `embed`, or `announcement` for a route that takes releases alone (see [Announcements](#announcements)). | `embed` |
| `mention` | A role its posts ping, an Atlas name or an id. Only this role is pinged, whatever a post's text says. | nobody |
| `as` | Whom its posts show as their author: `yui`, or `service` for the service each event comes from, such as GitHub with its logo (see [Posting as the service](#posting-as-the-service)). | `yui` |
| `ignored-senders` | Whose events are posted nowhere, by their name at the service, in any case. | the three bots above |
| `colors` | The colours of `released`, `merged` and `failed` posts, GitHub’s `push` and `closed-issue` posts, and `other` posts and digests, each a [palette](../configuration/index.md#style) name or a hex value. | as above; `other` has none |

Each channel gets an event once: of the routes that post to one channel, the first that takes the event posts it. The routes are in the order of their files' paths (`development.yml` before `releases.yml`, `products/identica.yml` after both), then in the order of each file. Above, a merged pull request of `whereareiam/Yui` is posted by `reviews` and not again by `development`; one of another account is posted by `development`. An Identica release is posted by `identica` and not again by `releases`. A route's name is taken once across all files. A route that names a channel, a role or a condition that does not exist stops Feeds from starting, and `/yui reload` keeps the routes that ran.

### Events

| Kind | Actions | From |
| --- | --- | --- |
| `release` | `published`, `prereleased` | GitHub, Forgejo, Modrinth |
| `push` | | GitHub, Forgejo |
| `pull_request` | `opened`, `closed`, `merged`, `reopened`, `approved`, `changes_requested`, `reviewed` | GitHub, Forgejo |
| `issue` | `opened`, `closed`, `reopened` | GitHub, Forgejo |
| `comment` | `issue`, `pull_request`, `commit`, `discussion`: what was commented on | GitHub, Forgejo |
| `discussion` | `created`, `answered` | GitHub |
| `star`, `fork` | | GitHub; Forgejo sends forks |
| `watch` | | none yet; GitHub's watch event is a star, so it is not posted twice |
| `workflow_failed` | | GitHub, Forgejo |
| `entry` | | news feeds |

A push is one post however many commits it has, listing the first five. A Modrinth version of the type `release` is `published`; a beta or alpha is `prereleased`.

### Conditions

`when` takes the conditions of [Permissions](../permissions/index.md) that are about an event, and `any`, `all` and `not` around them:

| Condition | Holds for an event |
| --- | --- |
| `feeds:source: [github, forgejo]` | from one of the sources: `github`, `forgejo`, `modrinth`, `rss` |
| `feeds:project: ["whereareiam/*"]` | of a project: a repository's full name, a Modrinth project's slug, a news feed's name |
| `feeds:visibility: public` | of a `public` or a `private` project; Forgejo's internal repositories are private |
| `feeds:sender: [asuna]` | by someone, by their name at the service |

Names match in any case, and `*` stands for any characters.

### Digests

A route with `digest` gathers the stars, forks and watches it takes and posts them together once the time has passed since the first: one embed for each project, with a line for each kind, how many and the first five names. Other events of the route are posted as they come. What a digest gathered survives a restart; a digest of a route removed in the meantime is dropped.

## What posts look like

On GitHub embeds, the sender’s name and avatar link to their profile. The title links to the event. For example, a push and a merge look like this:

```text
asuna
[whereareiam/Yui:dev] 1 new commit
bf28934 Add feeds

asuna
[whereareiam/Yui] Merged PR #42
Add feeds
feature/feeds → dev
```

A push links each short commit id and credits each author who differs from the sender. Issues, pull requests and discussions show their title below the action, followed by any excerpt. A push is blue and a closed issue is violet.

Other sources head their embeds with a link to the project and show the sender below. On Forgejo, a merged pull request names its target branch in the title and shows both branches in the footer.

Across sources, releases are green, merges purple and failed workflows red. Discord draws the remaining posts and digests in grey unless you set `colors.other`. Feeds uses the server’s `locale` and its own colours. To change the wording, edit `activity.yml` for GitHub actions, `posts.yml` for other titles, commit lines and announcements, and `digests.yml` for digests under `plugins/feeds/messages/<locale>/`.

### Posting as the service

A route with `as: service` posts each event under the name and logo of the service it comes from, such as GitHub, instead of Yui's. Yui posts through a webhook of its own in the channel, named `Feeds`, which it makes the first time and makes again when someone deletes it. It needs the permission to manage the channel's webhooks: give Yui's role *Manage Webhooks*, on the server or in the channel. Without it, the post is lost and the log says why. A digest sums up what Yui counted, so Yui posts it either way. A news feed's entries are posted under the feed's name; Forgejo and news feeds have no logo, so they show the webhook's own picture.

### Announcements

A route with `look: announcement` posts a release the way you would announce it yourself, as a message:

```text
# Update 3.0.1 - Fixes for Logins, Clusters and SQLite

Identica 3.0.1 fixes players left without a prompt or reason on the auth server, …

@Identica
[Download]  [Changes since 3.0.0]  [Release notes]
```

- The heading is the release notes' own when they open with one (`# …`); otherwise it is the project's name and the release, as `announcement` in `posts.yml` writes it.
- Below it is the notes' first paragraph, shortened to 1500 characters. HTML comments in the notes are left out.
- **Download** links the repository's website, as GitHub or Forgejo know it; without one there is no such button.
- **Changes since** compares the release with the one before it, which Yui asks GitHub or Forgejo for: for a release the last release before it, pre-releases left out, and for a pre-release the last one of either kind. Only a public repository is asked, without a token; when there is no release before it, or the service cannot be asked, there is no such button and the log says why.
- **Release notes** links the release, where its full notes and files are.

## Receiving webhooks

GitHub and Forgejo send their events to Yui's web endpoint, which is off until `settings.yml` names a port:

```yaml
# settings.yml
web:
  port: 8080
```

Yui then takes webhooks at `http://<host>:8080/webhooks/feeds-github` and `/webhooks/feeds-forgejo`. Put it behind your reverse proxy or ingress with HTTPS and make only `/webhooks/` public; see [Configuration](../configuration/index.md#settingsyml).

### GitHub

One GitHub App installed on your repositories sends every event, so there is nothing to set up per repository:

1. Create the App under your account's or organisation's **Settings > Developer settings > GitHub Apps > New GitHub App**.
2. Set **Webhook URL** to `https://<your host>/webhooks/feeds-github` and **Webhook secret** to a long random text.
3. Give it read-only **Repository permissions**: Metadata, Contents, Issues, Pull requests, Discussions and Actions.
4. Under **Subscribe to events**, tick Release, Push, Pull request, Pull request review, Pull request review comment, Issues, Issue comment, Discussion, Discussion comment, Commit comment, Star, Fork and Workflow run.
5. Create it, then **Install App** on all repositories or the ones Feeds should post.

Give Yui the secret, from the environment rather than the file:

```yaml
# plugins/feeds-github/settings.yml
secret: "${GITHUB_WEBHOOK_SECRET}"
```

A request not signed with the secret is refused with `401`, and so is every request while no secret is set.

#### Share a channel across GitHub accounts

One App can deliver events for several accounts to the same Yui endpoint. Before [allowing other accounts to install the App](https://docs.github.com/en/apps/creating-github-apps/registering-a-github-app/making-a-github-app-public-or-private), restrict **every route that accepts GitHub events**, including releases and digests. A route’s conditions apply only to that route. Another route without an owner restriction can still publish the same event.

For example, use this as the development route in `plugins/feeds/routes/development.yml`. Replace the owners and channel with yours.

```yaml
development:
  when:
    - feeds:source: [github]
    - feeds:visibility: public
    - feeds:project: ["whereareiam/*", "purpurcof/*"]
  events: [push, pull_request, issue, comment, workflow_failed]
  channel: development
  as: service
```

1. Run `/yui reload` and check that the routes loaded. Give Yui *Manage Webhooks* in the channel for `as: service`.
2. In the GitHub App settings, allow installation on **Any account**. Share the installation link, `https://github.com/apps/<app-slug>/installations/new`. The webhook secret stays with the App and Yui.
3. Each owner installs the App on their chosen repositories. Verify a delivery in Discord before disabling any direct GitHub webhook for the same events.

For another owner, add `"owner/*"` or individual repository names to `feeds:project` and reload. This condition checks the repository owner even when someone else pushed the commit. Use `feeds:sender` only to filter who acted.

### Forgejo

Add a webhook of the type Forgejo to a repository, or to an organisation for all its repositories, under **Settings > Webhooks**: the target URL `https://<your host>/webhooks/feeds-forgejo`, the content type `application/json`, a secret, and the events releases, push, fork, issues, issue comments, pull requests, pull request reviews and action run failures. Then:

```yaml
# plugins/feeds-forgejo/settings.yml
secret: "${FORGEJO_WEBHOOK_SECRET}"
```

### Modrinth

```yaml
# plugins/feeds-modrinth/settings.yml
projects: [yui, templify]
every: 30m
```

`projects` are slugs or ids. The first look at a project posts nothing and remembers its versions; each later look posts the versions it had not seen, the oldest first.

### News feeds

```yaml
# plugins/feeds-rss/settings.yml
feeds:
  minecraft: "https://www.minecraft.net/en-us/feeds/community-content/rss"
every: 30m
```

Each feed has a name of yours, which `feeds:project` matches. RSS 2.0, RSS 1.0 and Atom are read; like Modrinth, the first look posts nothing, and later ones post the new entries as plain text.
