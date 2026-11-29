package app.wolbridge;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.net.InetAddress;
import java.util.List;

/** Schermata di configurazione e stato, navigabile con il telecomando del Fire TV. */
public class MainActivity extends Activity {
    private EditText token, mac, pcIp, broadcast;
    private TextView status, pairing, log, webHint;
    private final Handler handler = new Handler();
    private ConfigServer web;

    private final Runnable refresher = new Runnable() {
        @Override public void run() {
            refreshStatus();
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        token = (EditText) findViewById(R.id.token);
        mac = (EditText) findViewById(R.id.mac);
        pcIp = (EditText) findViewById(R.id.pcIp);
        broadcast = (EditText) findViewById(R.id.broadcast);
        status = (TextView) findViewById(R.id.status);
        pairing = (TextView) findViewById(R.id.pairing);
        log = (TextView) findViewById(R.id.log);
        webHint = (TextView) findViewById(R.id.webHint);

        ((Button) findViewById(R.id.save)).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { save(); }
        });
        ((Button) findViewById(R.id.test)).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { testWake(); }
        });
        ((Button) findViewById(R.id.resetChats)).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Config c = new Config(MainActivity.this);
                c.clearChats();
                c.newPairCode();
                EventLog.add("Tutti gli utenti Telegram scollegati");
                refreshStatus();
            }
        });

        loadFields();
        if (new Config(this).isConfigured()) WolService.start(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web = new ConfigServer(this, new ConfigServer.Listener() {
            @Override public void onSaved() {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        loadFields();
                        WolService.restart(MainActivity.this);
                    }
                });
            }
        });
        web.start();
        handler.post(refresher);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refresher);
        if (web != null) web.stop();
        super.onPause();
    }

    private void loadFields() {
        Config c = new Config(this);
        token.setText("");
        token.setHint(c.token().isEmpty() ? "incolla o digita il token"
            : "già impostato (…" + c.token().substring(Math.max(0, c.token().length() - 4)) + ")");
        mac.setText(c.mac());
        pcIp.setText(c.pcIp());
        broadcast.setText(c.broadcast());
    }

    private void save() {
        String m = mac.getText().toString();
        try {
            WakeOnLan.parseMac(m);
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Config c = new Config(this);
        c.save(token.getText().toString(), m, pcIp.getText().toString(), broadcast.getText().toString());
        if (!c.isConfigured()) {
            Toast.makeText(this, "Serve il token del bot", Toast.LENGTH_LONG).show();
            return;
        }
        EventLog.add("Configurazione salvata");
        loadFields();
        WolService.restart(this);
        Toast.makeText(this, "Salvato, servizio avviato", Toast.LENGTH_SHORT).show();
    }

    private void testWake() {
        final Config c = new Config(this);
        if (c.mac().isEmpty()) {
            Toast.makeText(this, "Prima salva il MAC del PC", Toast.LENGTH_LONG).show();
            return;
        }
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    List<InetAddress> t = WakeOnLan.send(c.mac(), c.broadcast());
                    EventLog.add("Test: magic packet inviato (" + t.size() + " destinazioni)");
                } catch (Exception e) {
                    EventLog.add("Test fallito: " + e.getMessage());
                }
            }
        }).start();
    }

    private void refreshStatus() {
        Config c = new Config(this);
        String ip = WakeOnLan.localIp();
        webHint.setText(ip == null ? "Nessuna rete" :
            "Dal telefono (stessa rete) apri  http://" + ip + ":" + ConfigServer.PORT + "  per configurare più comodamente");
        status.setText("Stato: " + EventLog.serviceState);
        int n = c.chats().size();
        pairing.setText("Abbinamento Telegram\nInvia al tuo bot:\n\n/start " + c.pairCode()
            + "\n\nUtenti abbinati: " + n);
        log.setText(EventLog.dump());
    }
}
