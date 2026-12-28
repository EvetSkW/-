package ru.white.utils.render;

import ru.white.MoluchClient;

import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ArrayListView<T> implements List<T> {
   private final T[] array;

   public ArrayListView(T[] var1) {
      this.array = (T[])var1;
   }

   public ArrayListView(Collection<T> var1) {
      this((T[])var1.toArray());
   }

   public static <T> ArrayListView<T> copy(T[] var0) {
      return new ArrayListView<>((T[])Arrays.copyOf(var0, var0.length));
   }

   @Override
   public int size() {
      return this.array.length;
   }

   @Override
   public boolean isEmpty() {
      return this.array.length == 0;
   }

   @Override
   public boolean contains(Object var1) {
      for (Object var5 : this.array) {
         if (var1 == var5) {
            return true;
         }
      }

      return false;
   }

   @Override
   public Iterator<T> iterator() {
      return new ArrayListView.MoluchClient<>(this.array, 0);
   }

   @Override
   public Object[] toArray() {
      return Arrays.copyOf(this.array, this.array.length);
   }

   @Override
   public <T1> T1[] toArray(T1[] var1) {
      return (T1[])this.toArray();
   }

   @Override
   public boolean add(T var1) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean remove(Object var1) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean containsAll(Collection<?> var1) {
      for (Object var3 : var1) {
         if (!this.contains(var3)) {
            return false;
         }
      }

      return true;
   }

   @Override
   public boolean addAll(Collection<? extends T> var1) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean addAll(int var1, Collection<? extends T> var2) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean removeAll(Collection<?> var1) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean retainAll(Collection<?> var1) {
      throw new UnsupportedOperationException();
   }

   @Override
   public void clear() {
      throw new UnsupportedOperationException();
   }

   @Override
   public T get(int var1) {
      return this.array[var1];
   }

   @Override
   public T set(int var1, T var2) {
      throw new UnsupportedOperationException();
   }

   @Override
   public void add(int var1, T var2) {
      throw new UnsupportedOperationException();
   }

   @Override
   public T remove(int var1) {
      throw new UnsupportedOperationException();
   }

   @Override
   public int indexOf(Object var1) {
      for (int var2 = 0; var2 < this.array.length; var2++) {
         if (var1 == this.array[var2]) {
            return var2;
         }
      }

      return -1;
   }

   @Override
   public int lastIndexOf(Object var1) {
      for (int var2 = this.array.length - 1; var2 >= 0; var2--) {
         if (var1 == this.array[var2]) {
            return var2;
         }
      }

      return -1;
   }

   @Override
   public ListIterator<T> listIterator() {
      return new ArrayListView.MoluchClient<>(this.array, 0);
   }

   @Override
   public ListIterator<T> listIterator(int var1) {
      return new ArrayListView.MoluchClient<>(this.array, var1);
   }

   @Override
   public List<T> subList(int var1, int var2) {
      throw new UnsupportedOperationException();
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient<T> implements ListIterator<T> {
      private final T[] array;
      private int cursor;

      MoluchClient(T[] var1, int var2) {
         this.array = (T[])var1;
         this.cursor = var2;
      }

      @Override
      public boolean hasNext() {
         return this.cursor < this.array.length;
      }

      @Override
      public boolean hasPrevious() {
         return this.cursor > 0;
      }

      @Override
      public T next() {
         if (!this.hasNext()) {
            throw new NoSuchElementException();
         } else {
            return this.array[this.cursor++];
         }
      }

      @Override
      public T previous() {
         if (!this.hasPrevious()) {
            throw new NoSuchElementException();
         } else {
            return this.array[--this.cursor];
         }
      }

      @Override
      public int nextIndex() {
         return this.cursor;
      }

      @Override
      public int previousIndex() {
         return this.cursor - 1;
      }

      @Override
      public void remove() {
         throw new UnsupportedOperationException();
      }

      @Override
      public void set(T var1) {
         throw new UnsupportedOperationException();
      }

      @Override
      public void add(T var1) {
         throw new UnsupportedOperationException();
      }
   }
}

