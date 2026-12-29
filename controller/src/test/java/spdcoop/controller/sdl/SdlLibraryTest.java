package spdcoop.controller.sdl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SdlLibraryTest {
	@Test void everyComputerGetsItsOwn() {
		assertEquals("windows-x64/SDL3.dll", SdlLibrary.name("Windows 11", "amd64"));
		assertEquals("linux-x64/libSDL3.so", SdlLibrary.name("Linux", "amd64"));
		assertEquals("macos-arm64/libSDL3.dylib", SdlLibrary.name("Mac OS X", "aarch64"));
		assertEquals("macos-x64/libSDL3.dylib", SdlLibrary.name("Mac OS X", "x86_64"));
		assertEquals(null, SdlLibrary.name("Linux", "aarch64"));
	}

	@Test void theBuildPutsThemThere() {
		for (String[] s : new String[][] {{"Windows 11", "amd64"}, {"Linux", "amd64"}, {"Mac OS X", "aarch64"}, {"Mac OS X", "x86_64"}}) {
			String name = SdlLibrary.name(s[0], s[1]);
			assertTrue(SdlLibrary.class.getResource("/spdcoop/sdl/" + name) != null, name);
		}
	}
}
