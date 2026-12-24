---
title: Link sources
description: Let members link accounts of your service, with roles that follow and a step that asks in onboarding.
---

[Links](../../running/links/index.md) gives roles and channels a condition on who linked an account, and asks for the account in onboarding. How an account is linked, and whose it is, is a source's to prove: a plugin that depends on `links`, brings a `LinkSource` and tells `LinkService` who is linked.

```kotlin
// build.gradle.kts
dependencies {
    compileOnly("me.whereareiam.yui:links-api:<version>")
}

yuiPlugin {
    id.set("forum")
    main.set("com.example.forum.Forum")
    dependencies.add("links")
}
```

## Bringing the accounts

A bean of type `LinkSource` is all it takes; Yui hands it to Links while your plugin runs. This one links accounts of one forum by a code the forum shows; `ForumClient` and its form stand for your own service:

```java
@Component
@RequiredArgsConstructor
public class ForumAccounts implements LinkSource {
	private final ForumClient forum;

	@Override
	public @NotNull List<String> names() {
		return List.of("main");
	}

	@Override
	public @NotNull LinkInvitation invitation(@NotNull String name, long reader) {
		return new LinkInvitation("Link your forum account", "Open your profile and copy the code.", "Link account", null);
	}

	@Override
	public void begin(@NotNull String name, @NotNull ButtonInteractionEvent click) {
		click.replyModal(forum.codeForm()).queue();
	}

	@Override
	public @NotNull CompletableFuture<Boolean> isLinked(@NotNull String name, long member) {
		return forum.hasAccount(member);
	}
}
```

| Method | Means |
| --- | --- |
| `names` | What can be linked, such as each of several networks. With your plugin's id, a name makes the target server owners write: `forum:main`. |
| `invitation` | What the member reads where Links asks them, in their language. Take the texts from [your own](../texts/index.md). With a `page`, such as a sign-in of your website, the button opens that address. |
| `begin` | The member pressed the button of an invitation without a page. The click is yours to answer, with a form or a private reply. Leave it out when every invitation has a page. |
| `isLinked` | Asked when a member reaches the step and Links knows no account of theirs. Complete it with `false` when you cannot tell. |

Prove the account is the member's before you report it: a code the service shows only to its owner, or a sign-in there. Roles and channels follow whoever you say is linked.

## Telling who is linked

```java
LinkTarget main = LinkTarget.of("forum", "main");

links.replace(main, Map.of(member, Set.of("account-7")));
links.linked(main, other, "account-8");
links.unlinked(main, other, "account-8");
```

`replace` takes all links of a target: call it once your plugin can read them, and again from time to time if changes may be missed. Until then `links:linked` lets nobody pass, and roles that follow it stay as they are, since Links stores nothing. `linked` and `unlinked` tell each change as it happens; `linked` also moves on a member who waits in onboarding.

## Testing it

`InMemoryLinkService`, from `testImplementation(testFixtures("me.whereareiam.yui:links-api:<yui version>"))`, keeps what your plugin told (see [Testing](../testing/index.md)).
