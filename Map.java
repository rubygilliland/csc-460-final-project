import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Map<K, V> {
	private static class Entry<K, V> {
		K key;
		V value;
		
		Entry(K key, V value) {
			this.key = key;
			this.value = value;
		}
	}
	
	private List<Entry<K, V>> entries = null;
	
	public Map() {
		this.entries = new ArrayList<>();
	}
	
	public void put(K key, V value) {
		for (Entry<K, V> entry : entries) {
			if (Objects.equals(entry.key, key)) {
				entry.value = value;
				return;
			}
		}
		entries.add(new Entry<>(key, value));
	}
	
	public V get(K key) {
		for (Entry<K, V> entry: entries) {
			if (Objects.equals(entry.key, key)) {
				return entry.value;
			}
		}
		return null;
	}
	
	public V remove(K key) {
		for (int i = 0; i < entries.size(); i++) {
			if (Objects.equals(entries.get(i).key, key)) {
				return entries.remove(i).value;
			}
		}
		return null;
	}
	
	public int size() {
		return entries.size();
	}
}
