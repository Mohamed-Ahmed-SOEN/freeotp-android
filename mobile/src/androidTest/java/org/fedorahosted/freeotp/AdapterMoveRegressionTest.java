package org.fedorahosted.freeotp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;
import android.os.Looper;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Arrays;
import java.util.UUID;
import org.fedorahosted.freeotp.main.Adapter;
import org.json.JSONArray;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

public class AdapterMoveRegressionTest {
    private static final String A = "00000001-0000-0000-0000-000000000000";
    private static final String B = "00000002-0000-0000-0000-000000000000";
    private static final String C = "00000003-0000-0000-0000-000000000000";

    private SharedPreferences preferences;
    private Adapter adapter;
    private int moveNotifications;

    @BeforeClass
    public static void prepareLooper() {
        if (Looper.myLooper() == null) {
            Looper.prepare();
        }
    }

    @Before
    public void seedOrder() throws Exception {
        seed(A, B, C);
    }

    private void seed(String... order) throws Exception {
        Context context = new Context();
        preferences = context.getSharedPreferences("tokenStore", android.content.Context.MODE_PRIVATE);
        assertTrue(preferences.edit()
                .putString("tokenOrder", new JSONArray(Arrays.asList(order)).toString()).commit());
        adapter = new Adapter(context, selected -> {});
        moveNotifications = 0;
        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onItemRangeMoved(int fromPosition, int toPosition, int itemCount) {
                moveNotifications++;
            }
        });
    }

    @Test
    public void moveEarlierPreservesBothOrders() throws Exception {
        adapter.move(2, 0);
        assertOrder(C, A, B);
        assertEquals(1, moveNotifications);
    }

    @Test
    public void moveLaterPreservesBothOrders() throws Exception {
        adapter.move(0, 2);
        assertOrder(B, C, A);
        assertEquals(1, moveNotifications);
    }

    @Test
    public void moveToSamePositionPreservesBothOrders() throws Exception {
        adapter.move(1, 1);
        assertOrder(A, B, C);
    }

    @Test
    public void negativeSourcePreservesState() throws Exception {
        assertRejectedMove(-1, 0);
    }

    @Test
    public void sourceAtSizePreservesState() throws Exception {
        assertRejectedMove(3, 0);
    }

    @Test
    public void minimumIntegerSourcePreservesState() throws Exception {
        assertRejectedMove(Integer.MIN_VALUE, 0);
    }

    @Test
    public void maximumIntegerSourcePreservesState() throws Exception {
        assertRejectedMove(Integer.MAX_VALUE, 0);
    }

    @Test
    public void negativeDestinationPreservesState() throws Exception {
        assertRejectedMove(0, -1);
    }

    @Test
    public void destinationAtSizePreservesState() throws Exception {
        assertRejectedMove(0, 3);
    }

    @Test
    public void minimumIntegerDestinationPreservesState() throws Exception {
        assertRejectedMove(0, Integer.MIN_VALUE);
    }

    @Test
    public void maximumIntegerDestinationPreservesState() throws Exception {
        assertRejectedMove(0, Integer.MAX_VALUE);
    }

    @Test
    public void emptyListRejectsMoveWithoutNotification() throws Exception {
        seed();
        assertThrows(IndexOutOfBoundsException.class, () -> adapter.move(0, 0));
        assertOrder();
        assertEquals(0, moveNotifications);
    }

    @Test
    public void singleTokenCanRemainInPlace() throws Exception {
        seed(A);
        adapter.move(0, 0);
        assertOrder(A);
    }

    @Test
    public void singleTokenRejectsInvalidDestinationWithoutRemoval() throws Exception {
        seed(A);
        assertThrows(IndexOutOfBoundsException.class, () -> adapter.move(0, 1));
        assertOrder(A);
        assertEquals(0, moveNotifications);
    }

    @Test
    public void validMoveUpdatesSelectionAndNotifiesOnce() throws Exception {
        adapter.setSelected(0, true);
        adapter.move(0, 2);
        assertOrder(B, C, A);
        assertEquals("[2]", adapter.getSelected().toString());
        assertEquals(1, moveNotifications);
    }

    @Test
    public void invalidMovePreservesSelectionWithoutNotification() throws Exception {
        adapter.setSelected(0, true);
        assertRejectedMove(0, -1);
        assertEquals("[0]", adapter.getSelected().toString());
    }

    private void assertRejectedMove(int from, int to) throws Exception {
        assertThrows(IndexOutOfBoundsException.class, () -> adapter.move(from, to));
        assertOrder(A, B, C);
        assertEquals(0, moveNotifications);
    }

    private void assertOrder(String... expected) throws Exception {
        assertEquals(new JSONArray(Arrays.asList(expected)).toString(),
                preferences.getString("tokenOrder", "[]"));
        assertEquals(expected.length, adapter.getItemCount());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(UUID.fromString(expected[i]).getMostSignificantBits(), adapter.getItemId(i));
        }
    }
}
