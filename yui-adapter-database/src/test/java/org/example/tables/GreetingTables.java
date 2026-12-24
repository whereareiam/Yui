package org.example.tables;

import me.whereareiam.yui.api.persistence.Tables;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * A plugin's main class with tables, as a test plugin would have it.
 */
@Tables
@ComponentScan
@Configuration
public class GreetingTables {
}
