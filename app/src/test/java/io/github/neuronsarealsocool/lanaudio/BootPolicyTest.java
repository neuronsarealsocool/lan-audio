package io.github.neuronsarealsocool.lanaudio;
import org.junit.Test;
import static org.junit.Assert.*;

public class BootPolicyTest {
    @Test public void disabledDoesNothing(){assertFalse(BootPolicy.shouldStart(false,31,7,-1));}
    @Test public void supportedVersionsAndNewerRestrictions(){
        for(int sdk:new int[]{23,24,31,34})assertTrue(BootPolicy.shouldStart(true,sdk,7,-1));
        for(int sdk:new int[]{22,35,36,37})assertFalse(BootPolicy.shouldStart(true,sdk,7,-1));
    }
    @Test public void unlockDoesNotRestartStoppedSessionButNextBootDoes(){
        assertFalse(BootPolicy.shouldStart(true,31,7,7));
        assertTrue(BootPolicy.shouldStart(true,31,8,7));
    }
    @Test public void unknownBootCountKeepsLegacySupport(){assertTrue(BootPolicy.shouldStart(true,23,-1,-1));}
}
