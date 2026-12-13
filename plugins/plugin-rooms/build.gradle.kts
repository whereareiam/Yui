plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Rooms for Yui: members open voice channels of their own, by joining a door or with /room, and run them from a panel."

dependencies {
    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.spring.boot.data.jpa)
}

yuiPlugin {
    id.set("rooms")
    main.set("me.whereareiam.yui.rooms.Rooms")
    updates.set("GITHUB:whereareiam/Yui")
}
