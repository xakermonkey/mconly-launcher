package ru.minecraftonly.launcher;

public class MemoryProfile {
    public int minMemoryMb = Environment.DEFAULT_MEMORY_MB;
    public int allocatedMemoryMb;
    public boolean isDefaultMemory;

    public MemoryProfile(boolean z) {
        this.allocatedMemoryMb = Environment.DEFAULT_MEMORY_MB;
        if (Environment.selectedMemoryMb > 0 && !z) {
            this.isDefaultMemory = false;
            this.allocatedMemoryMb = Environment.selectedMemoryMb;
        } else {
            this.isDefaultMemory = true;
        }
    }

    public MemoryProfile(String s) {
        this.allocatedMemoryMb = Environment.DEFAULT_MEMORY_MB;
        String[] data = s.split(";");
        this.isDefaultMemory = data[0].equals("true");
        this.allocatedMemoryMb = Integer.parseInt(data[1]);
    }

    public int getMemoryMb() {
        if (this.isDefaultMemory) {
            int memory = (int) (0.25d * Util.getSystemMemoryMb());
            return Math.max(memory, this.minMemoryMb);
        }
        return this.allocatedMemoryMb;
    }

    public void setAllocatedMemoryMb(int v) {
        if (v == this.allocatedMemoryMb) {
            return;
        }
        this.isDefaultMemory = false;
        this.allocatedMemoryMb = v;
    }

    public String toString() {
        return this.isDefaultMemory + ";" + this.allocatedMemoryMb;
    }
}
