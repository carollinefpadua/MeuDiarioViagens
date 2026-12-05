package br.edu.uemg.meudiarioviagens;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;

import br.edu.uemg.meudiarioviagens.DAO.ViagensDAO;
import br.edu.uemg.meudiarioviagens.Model.ViagemModel;

//Tela 4: mapa (OpenStreetMap / osmdroid) com um marcador por viagem
//Recurso: Internet (os pedaços do mapa são baixados da rede)
public class Mapa extends AppCompatActivity {

    private MapView mapView;
    private TextView txtInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //Recomendações do OSMDROID
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_mapa);

        mapView = findViewById(R.id.mapView);
        txtInfo = findViewById(R.id.txtInfo);

        //Configurações iniciais do mapa
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setTilesScaledToDpi(true);
    }

    private void carregarMarcadores(){
        mapView.getOverlays().clear();

        ViagensDAO viagensDAO = new ViagensDAO(Mapa.this);
        ArrayList<ViagemModel> viagens = viagensDAO.listarViagens();
        viagensDAO.close();

        List<GeoPoint> pontos = new ArrayList<>();
        for(ViagemModel v : viagens){
            if(!v.temLocalizacao()) continue;
            GeoPoint ponto = new GeoPoint(v.getLatitude(), v.getLongitude());
            pontos.add(ponto);

            Marker marcador = new Marker(mapView);
            marcador.setPosition(ponto);
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcador.setTitle(v.getTitulo());
            marcador.setSnippet(v.getLocal() + " · " + v.getData());
            //toque no marcador: mostra o balão; toque de novo: abre o detalhe
            marcador.setOnMarkerClickListener((m, mapa) -> {
                if(m.isInfoWindowShown()){
                    Intent intent = new Intent(Mapa.this, DetalheViagem.class);
                    intent.putExtra("viagem", v);
                    startActivity(intent);
                }else{
                    m.showInfoWindow();
                }
                return true;
            });
            mapView.getOverlays().add(marcador);
        }

        txtInfo.setText(pontos.size() + " de " + viagens.size()
                + " viagens com localização. Toque duas vezes no marcador para abrir.");

        //centraliza o mapa nas viagens
        if(pontos.isEmpty()){
            //sem viagens com GPS: mostra o Brasil
            mapView.getController().setZoom(4.0);
            mapView.getController().setCenter(new GeoPoint(-14.2, -51.9));
        }else if(pontos.size() == 1){
            mapView.getController().setZoom(14.0);
            mapView.getController().setCenter(pontos.get(0));
        }else{
            BoundingBox area = BoundingBox.fromGeoPoints(pontos);
            //espera o mapa ter tamanho na tela para enquadrar todos os pontos
            mapView.post(() -> mapView.zoomToBoundingBox(area.increaseByScale(1.3f), false));
        }
        mapView.invalidate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
        carregarMarcadores();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
    }
}
