"""Exercise the real mill method against a graveyard that consumes its input stacks."""
from pathlib import Path
import subprocess
import tempfile

root = Path(__file__).resolve().parents[2]
sources = [root / prefix / 'src/main/java/com/spider/mtgcard/deckcontrol/DeckControlBlockEntity.java'
           for prefix in ('', 'common', 'fabric', 'neoforge')]
for source in sources:
    if not source.exists():
        continue
    text = source.read_text(encoding='utf-8')
    start = text.index('    public List<ItemStack> millTopWithResult(int n)')
    brace = text.index('{', start)
    depth, end = 1, brace + 1
    while depth:
        depth += (text[end] == '{') - (text[end] == '}')
        end += 1
    method = text[start:end].replace('net.minecraft.server.level.ServerLevel', 'ServerLevel')
    fixture = r'''
import java.util.*;
public class MillCheck {
    static class ItemStack {
        String key; int count;
        ItemStack(String key) { this.key=key; count=1; }
        boolean isEmpty() { return count==0; }
        ItemStack copy() { ItemStack s=new ItemStack(key); s.count=count; return s; }
    }
    record DeckRef(int slot, String key) {}
    static class Direction {}
    static class DeckControlBlock { static final Object FACING=new Object(); }
    static class State { Direction getValue(Object ignored) { return new Direction(); } }
    static class ServerLevel { boolean isClientSide() { return false; } }
    static class DeckboxBlockEntity {
        Map<Integer,ItemStack> cards=new HashMap<>();
        ItemStack getStack(int slot) { return cards.getOrDefault(slot, empty()); }
        ItemStack removeStack(int slot) { return cards.remove(slot); }
        void sync() {}
    }
    static ItemStack empty() { ItemStack s=new ItemStack(""); s.count=0; return s; }
    ServerLevel level=new ServerLevel(); Object worldPosition=new Object();
    DeckboxBlockEntity db=new DeckboxBlockEntity();
    List<DeckRef> libraryOrder=new ArrayList<>();
    boolean graveyard=true; int ejected=0, deposited=0;
    DeckboxBlockEntity findOrLinkDeckbox() { return db; }
    void ensureLinkedAndBuilt() {}
    State getBlockState() { return new State(); }
    String computeKey(ItemStack stack) { return stack.key; }
    void reconcileLibraryOrder(DeckboxBlockEntity db) {}
    boolean isLibraryOrderConsistent(DeckboxBlockEntity db) { return true; }
    void rebuildLibraryOrder(DeckboxBlockEntity db) {}
    Object findAdjacentGraveyard(ServerLevel l,Object p) { return graveyard ? new Object() : null; }
    List<ItemStack> tryPutIntoGraveyard(Object g,List<ItemStack> stacks) {
        for (ItemStack s:stacks) { deposited++; s.count=0; }
        stacks.clear(); return List.of();
    }
    void ejectOutBack(ServerLevel l,Object p,Direction d,List<ItemStack> stacks) { ejected+=stacks.size(); }
    void setChanged() {} void syncSelf() {}
    void add(int n) { for (int i=0;i<n;i++) { String k="card"+i; db.cards.put(i,new ItemStack(k)); libraryOrder.add(new DeckRef(i,k)); } }
    static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    METHOD
    public static void main(String[] args) {
        MillCheck c=new MillCheck(); c.add(3);
        List<ItemStack> cards=c.millTopWithResult(2);
        check(cards.size()==2 && cards.get(0).key.equals("card0") && cards.get(1).key.equals("card1"));
        check(cards.stream().allMatch(s->s.count==1));
        check(c.deposited==2 && c.libraryOrder.size()==1 && c.db.cards.size()==1);
        check(c.millTopWithResult(99).size()==1 && c.millTopWithResult(1).isEmpty());
        c=new MillCheck(); c.add(3); c.graveyard=false;
        check(c.millTopWithResult(99).size()==3 && c.ejected==3 && c.deposited==0);
        c=new MillCheck(); c.add(3); c.db.cards.get(1).key="stale";
        check(c.millTopWithResult(3).size()==1 && c.deposited==1);
        c=new MillCheck(); c.db=null;
        check(c.millTopWithResult(1).isEmpty());
        System.out.println("PASS: actual milled cards, detached snapshots, short/empty library, partial mill, missing deckbox and ejection");
    }
}
'''.replace('METHOD', method)
    with tempfile.TemporaryDirectory() as directory:
        path = Path(directory) / 'MillCheck.java'
        path.write_text(fixture, encoding='utf-8')
        subprocess.run(['javac', '-d', directory, str(path)], check=True)
        subprocess.run(['java', '-cp', directory, 'MillCheck'], check=True)
    print(source.relative_to(root))
