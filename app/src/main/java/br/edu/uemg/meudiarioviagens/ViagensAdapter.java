package br.edu.uemg.meudiarioviagens;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.ArrayList;

import br.edu.uemg.meudiarioviagens.Model.ViagemModel;

//Adapter personalizado: mostra miniatura da foto + título + local e data
public class ViagensAdapter extends ArrayAdapter<ViagemModel> {

    public ViagensAdapter(Context context, ArrayList<ViagemModel> viagens){
        super(context, 0, viagens);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if(convertView == null){
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_viagem, parent, false);
        }
        ViagemModel viagem = getItem(position);

        ImageView imgMiniatura = convertView.findViewById(R.id.imgMiniatura);
        TextView txtTitulo = convertView.findViewById(R.id.txtItemTitulo);
        TextView txtLocalData = convertView.findViewById(R.id.txtItemLocalData);

        txtTitulo.setText(viagem.getTitulo());
        txtLocalData.setText(viagem.getLocal() + " · " + viagem.getData());

        Bitmap miniatura = Imagens.carregarReduzida(viagem.getCaminhoFoto(), 128);
        if(miniatura != null){
            imgMiniatura.setImageBitmap(miniatura);
        }else{
            imgMiniatura.setImageResource(android.R.drawable.ic_menu_camera);
        }
        return convertView;
    }
}
