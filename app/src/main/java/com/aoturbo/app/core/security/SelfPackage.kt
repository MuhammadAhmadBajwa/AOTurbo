package com.aoturbo.app.core.security

private val selfPackages = setOf("com.aoturbo.app", "com.aoturbo.app.debug")

/**
 * True only for AOTurbo's own exact package names. AOTurbo must never restrict itself,
 * or a running optimization would be stopped halfway.
 */
fun isSelfPackage(packageName: String): Boolean = packageName in selfPackages
