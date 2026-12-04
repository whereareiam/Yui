package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.UpdateCheckMessages;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.type.update.UpdateTarget;
import me.whereareiam.yui.api.update.UpdateService;
import me.whereareiam.yui.api.util.Components;
import me.whereareiam.yui.api.util.style.StyleKit;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * Command for manually checking updates for the core framework and plugins.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateCheckCommand {
    private static final String PLUGIN_SELECT_LISTENER = "update_check_plugin_select";
    private static final UpdateCheckMessages MESSAGES = new GeneratedCommandMessages().updateCheck();

    private final UpdateService updateService;
    private final PluginManager pluginManager;
    private final TextService texts;

    @Definition("update-check")
    @Command("update <target>")
    public void onCommand(Interaction interaction, @Argument("target") UpdateTarget target) {
        interaction.deferReply(true).queue();
        Fluctlight fluctlight = interaction.fluctlight();

        switch (target) {
            case CORE -> checkYui(interaction, fluctlight);
            case ALL -> checkAllPlugins(interaction, fluctlight);
            case PLUGIN -> showPluginSelection(interaction, fluctlight);
        }
    }

    private void checkYui(Interaction interaction, Fluctlight fluctlight) {
        log.debug("Checking core updates (triggered by {})", fluctlight.getUser().getAsTag());

        try {
            updateService.checkUpdates();

            EmbedBuilder embed = StyleKit.embeds().success();
            embed.setTitle(texts.resolve(MESSAGES.check().core().title(), fluctlight));
            embed.setDescription(texts.resolve(MESSAGES.check().core().description(), fluctlight));

            interaction.getHook().editOriginalEmbeds(embed.build()).queue();
        } catch (Exception e) {
            handleError(interaction, fluctlight, e);
        }
    }

    private void checkAllPlugins(Interaction interaction, Fluctlight fluctlight) {
        log.debug("Checking all plugin updates (triggered by {})", fluctlight.getUser().getAsTag());

        try {
            updateService.checkAllPluginUpdates();

            EmbedBuilder embed = StyleKit.embeds().success();
            embed.setTitle(texts.resolve(MESSAGES.check().all().title(), fluctlight));
            embed.setDescription(texts.resolve(MESSAGES.check().all().description(), fluctlight));

            interaction.getHook().editOriginalEmbeds(embed.build()).queue();
        } catch (Exception e) {
            handleError(interaction, fluctlight, e);
        }
    }

    private void showPluginSelection(Interaction interaction, Fluctlight fluctlight) {
        Collection<InstalledExtension> plugins = pluginManager.plugins().stream()
                .filter(plugin -> plugin.getDescriptor() != null)
                .toList();

        if (plugins.isEmpty()) {
            EmbedBuilder embed = StyleKit.embeds().warning();
            embed.setTitle(texts.resolve(MESSAGES.selection().noPlugins().title(), fluctlight));
            embed.setDescription(texts.resolve(MESSAGES.selection().noPlugins().description(), fluctlight));
            interaction.getHook().editOriginalEmbeds(embed.build()).queue();
            return;
        }

        List<SelectOption> options = plugins.stream()
                .map(p -> SelectOption.of(
                        p.getDescriptor().getName(),
                        p.getDescriptor().getId()
                ).withDescription("v" + p.getDescriptor().getVersion()))
                .toList();

        StringSelectMenu menu = Components.menu(PLUGIN_SELECT_LISTENER)
                .setPlaceholder(texts.resolve(MESSAGES.selection().placeholder(), fluctlight))
                .addOptions(options)
                .build();

        EmbedBuilder embed = StyleKit.embeds().info();
        embed.setTitle(texts.resolve(MESSAGES.selection().title(), fluctlight));
        embed.setDescription(texts.resolve(MESSAGES.selection().description(), fluctlight));

        interaction.getHook()
                .editOriginalEmbeds(embed.build())
                .setComponents(ActionRow.of(menu))
                .queue();
    }

    @ComponentListener(PLUGIN_SELECT_LISTENER)
    public void onPluginSelect(Fluctlight fluctlight, StringSelectInteractionEvent event) {
        event.deferEdit().queue();

        String pluginId = event.getValues().getFirst();

        try {
            log.debug("Checking updates for plugin '{}' (triggered by {})",
                    pluginId, fluctlight.getUser().getAsTag());
            updateService.checkPluginUpdates(pluginId);

            EmbedBuilder embed = StyleKit.embeds().success();
            embed.setTitle(texts.resolve(MESSAGES.check().plugin().title(), fluctlight));
            embed.setDescription(texts.resolve(MESSAGES.check().plugin().description(), fluctlight));

            event.getHook().editOriginalEmbeds(embed.build()).setComponents().queue();
        } catch (Exception e) {
            log.error("Error checking updates for plugin '{}'", pluginId, e);

            EmbedBuilder errorEmbed = StyleKit.embeds().error();
            errorEmbed.setTitle(texts.resolve(MESSAGES.check().error().title(), fluctlight));
            errorEmbed.setDescription(texts.resolve(MESSAGES.check().error().description(), fluctlight));

            event.getHook().editOriginalEmbeds(errorEmbed.build()).setComponents().queue();
        }
    }

    private void handleError(Interaction interaction, Fluctlight fluctlight, Exception e) {
        log.error("Error checking updates", e);

        EmbedBuilder errorEmbed = StyleKit.embeds().error();
        errorEmbed.setTitle(texts.resolve(MESSAGES.check().error().title(), fluctlight));
        errorEmbed.setDescription(texts.resolve(MESSAGES.check().error().description(), fluctlight));

        interaction.getHook().editOriginalEmbeds(errorEmbed.build()).queue();
    }
}
