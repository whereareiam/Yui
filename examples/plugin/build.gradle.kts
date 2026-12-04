plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
}

description = "An example plugin of Yui: a settings file, a command and its texts. Copy it to start a plugin."

yuiPlugin {
    id.set("greeting")
    main.set("me.whereareiam.yui.example.Greeting")
}
