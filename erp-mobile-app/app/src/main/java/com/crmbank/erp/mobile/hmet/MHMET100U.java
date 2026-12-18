package com.crmbank.erp.mobile.hmet;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatButton;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.crmbank.erp.mobile.ApiService;
import com.crmbank.erp.mobile.BaseActivity;
import com.crmbank.erp.mobile.PopupAdapter;
import com.crmbank.erp.mobile.R;
import com.crmbank.erp.mobile.RetrofitClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 🚀 [MHMET100U] 회의록 조회 프로그램 (모바일 - 백엔드 파라미터 meetingtit 정밀 연동)
 */
public class MHMET100U extends BaseActivity {

    private TextView tvMeetingDt, tvAudioFile;
    private EditText etMeetingTime, etLocation, etHostNm, etMeetingTit, etSttText, etSummary, etContent;
    private ApiService apiService;
    private String cmpycd = "COIT";

    @Override
    protected String getProgramTitle() {
        return "회의록 조회";
    }

    @Override
    protected String getProgramId() {
        return "HMET100U";
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hmet100u);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        cmpycd = prefs.getString("cmpycd", "COIT").trim();

        apiService = RetrofitClient.getApiService();

        TextView tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        if (tvHeaderTitle != null) tvHeaderTitle.setText("회의록 조회 (HMET100U)");

        tvMeetingDt = findViewById(R.id.tvMeetingDt);
        etMeetingTime = findViewById(R.id.etMeetingTime);
        etLocation = findViewById(R.id.etLocation);
        etHostNm = findViewById(R.id.etHostNm);
        etMeetingTit = findViewById(R.id.etMeetingTit);
        tvAudioFile = findViewById(R.id.tvAudioFile);
        etSttText = findViewById(R.id.etSttText);
        etSummary = findViewById(R.id.etSummary);
        etContent = findViewById(R.id.etContent);

        AppCompatButton btnSearch = findViewById(R.id.btnSearch);
        btnSearch.setOnClickListener(v -> openMeetingSearchPopup());

        // 진입 시 최신 회의록 자동 조회
        loadLatestMeeting();
    }

    private void loadLatestMeeting() {
        Map<String, Object> params = new HashMap<>();
        params.put("cmpycd", cmpycd);
        params.put("meetingtit", "");

        apiService.getHmetMaster(params).enqueue(new Callback<List<Map<String, Object>>>() {
            @Override
            public void onResponse(@NonNull Call<List<Map<String, Object>>> call, @NonNull Response<List<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    populateDetail(response.body().get(0));
                }
            }
            @Override public void onFailure(@NonNull Call<List<Map<String, Object>>> call, @NonNull Throwable t) {}
        });
    }

    private void openMeetingSearchPopup() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_customer_search, null);
        builder.setView(dialogView);

        TextView tvTitle = dialogView.findViewById(R.id.tvTitle);
        if (tvTitle != null) tvTitle.setText("회의록 검색");

        EditText etSearch = dialogView.findViewById(R.id.etSearchQuery);
        if (etSearch != null) etSearch.setHint("회의 제목 입력");

        RecyclerView rv = dialogView.findViewById(R.id.rvPopupList);
        rv.setLayoutManager(new LinearLayoutManager(this));

        List<Map<String, Object>> list = new ArrayList<>();
        AlertDialog dialog = builder.create();

        PopupAdapter popupAdapter = new PopupAdapter(list, "CUST", item -> {
            populateDetail(item);
            dialog.dismiss();
        });
        rv.setAdapter(popupAdapter);

        View.OnClickListener searchClick = v -> {
            Map<String, Object> params = new HashMap<>();
            params.put("cmpycd", cmpycd);
            String keyword = etSearch != null ? etSearch.getText().toString().trim() : "";
            if (!keyword.isEmpty()) {
                params.put("meetingtit", keyword); // 👈 백엔드 selectMeetingMaster 필수 파라미터 meetingtit
                params.put("title", keyword);
            }

            apiService.getHmetMaster(params).enqueue(new Callback<List<Map<String, Object>>>() {
                @Override
                public void onResponse(@NonNull Call<List<Map<String, Object>>> call, @NonNull Response<List<Map<String, Object>>> response) {
                    if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                        list.clear();
                        for (Map<String, Object> m : response.body()) {
                            Map<String, Object> mapped = new HashMap<>(m);
                            String titleStr = getStringVal(m, "meetingtit");
                            String dtStr = getStringVal(m, "meetingdt");
                            String hostStr = getStringVal(m, "hostnm");
                            mapped.put("custnm", "[회의제목] " + titleStr + " | [일자] " + dtStr + (hostStr.isEmpty() ? "" : " | 주관: " + hostStr));
                            mapped.put("custcd", getStringVal(m, "meetingid"));
                            list.add(mapped);
                        }
                        popupAdapter.notifyDataSetChanged();
                        Toast.makeText(MHMET100U.this, "조회되었습니다. (" + list.size() + "건)", Toast.LENGTH_SHORT).show();
                    } else {
                        list.clear();
                        popupAdapter.notifyDataSetChanged();
                        Toast.makeText(MHMET100U.this, "조회된 회의록이 없습니다.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<List<Map<String, Object>>> call, @NonNull Throwable t) {
                    Toast.makeText(MHMET100U.this, "네트워크 오류: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        };

        dialogView.findViewById(R.id.btnSearch).setOnClickListener(searchClick);
        dialogView.findViewById(R.id.btnClose).setOnClickListener(v -> dialog.dismiss());
        dialog.show();

        searchClick.onClick(null);
    }

    private void populateDetail(Map<String, Object> item) {
        if (item == null) return;
        tvMeetingDt.setText(getStringVal(item, "meetingdt"));
        etMeetingTime.setText(getStringVal(item, "meetingtime"));
        etLocation.setText(getStringVal(item, "location"));
        etHostNm.setText(getStringVal(item, "hostnm"));
        etMeetingTit.setText(getStringVal(item, "meetingtit"));
        
        String audioPath = getStringVal(item, "audio_file_path");
        if (audioPath.isEmpty()) audioPath = getStringVal(item, "audiofilepath");
        tvAudioFile.setText(audioPath.isEmpty() ? "첨부된 녹취 파일 없음" : audioPath);
        
        String stt = getStringVal(item, "stt_text");
        if (stt.isEmpty()) stt = getStringVal(item, "stttext");
        etSttText.setText(stt);
        
        etSummary.setText(getStringVal(item, "summary"));
        etContent.setText(getStringVal(item, "content"));
    }

    private String getStringVal(Map<String, Object> map, String key) {
        if (map == null || key == null) return "";
        Object val = map.get(key);
        if (val == null) val = map.get(key.toLowerCase(Locale.ROOT));
        if (val == null) val = map.get(key.toUpperCase(Locale.ROOT));
        return val != null ? String.valueOf(val).trim() : "";
    }
}
