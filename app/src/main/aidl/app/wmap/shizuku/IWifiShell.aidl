package app.wmap.shizuku;

import android.os.Bundle;

interface IWifiShell {
    // Transaction code Shizuku uses to stop the service.
    void destroy() = 16777114;

    Bundle run(in String[] args) = 1;

    boolean disconnect() = 2;
}
